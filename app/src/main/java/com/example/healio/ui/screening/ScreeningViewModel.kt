package com.example.healio.ui.screening

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healio.data.repository.ScreeningDraftPayload
import com.example.healio.data.repository.ScreeningSessionStore
import com.example.healio.domain.engine.AnswerOption
import com.example.healio.domain.engine.AnswerType
import com.example.healio.domain.engine.AnswerTypeCatalog
import com.example.healio.domain.engine.ChestOpenerChoice
import com.example.healio.domain.engine.ClinicalSupplement
import com.example.healio.domain.engine.HybridScreeningEvaluator
import com.example.healio.domain.engine.HybridScreeningInput
import com.example.healio.domain.engine.HybridScreeningResult
import com.example.healio.domain.engine.PainLocationOption
import com.example.healio.domain.engine.PathwayPlan
import com.example.healio.domain.engine.PathwaySymptomStep
import com.example.healio.domain.engine.ScreeningPathwayCatalog
import com.example.healio.domain.engine.ScreeningSubject
import com.example.healio.domain.engine.SymptomAnswer
import com.example.healio.domain.engine.TriggerOption
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.domain.model.SymptomInfo
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID

/**
 * Urutan langkah alur Core Screening terbaru sesuai Keputusan K10 (PRD Revisi 3):
 * SUBJECT → COMPLAINT (1 keluhan utama) → RED_FLAG (G17–G23 urut jalur) → CONTEXT (F01–F04, E11)
 * → TRIGGERS (E01–E10 + E09) → PATHWAY_OPENER (A/D) → SYMPTOMS (gerbang + silang G16)
 * → ADDITIONAL_COMPLAINT ("Ada keluhan lain?") → RESULT (S5/S6).
 */
enum class ScreeningStep {
    SUBJECT,
    COMPLAINT,
    RED_FLAG,
    CONTEXT,
    TRIGGERS,
    PATHWAY_OPENER,
    SYMPTOMS,
    ADDITIONAL_COMPLAINT,
    RESULT,
}

@Immutable
data class ContextOption(
    val id: String,
    val title: String,
    val description: String,
    val femaleOnly: Boolean = false,
)

/** Daftar opsi kontekstual granular F02, F03, dan F04 sesuai panduan klinis (FUNC-03). */
object ContextFactorCatalog {
    const val PREGNANT = "PREGNANT"
    const val CHRONIC_DISEASE = "CHRONIC_DISEASE"
    const val IMMUNOCOMPROMISED = "IMMUNOCOMPROMISED"

    val vulnerableOptions: List<ContextOption> = listOf(
        ContextOption(
            id = PREGNANT,
            title = "Sedang hamil",
            description = "Kehamilan memerlukan kewaspadaan ekstra terhadap dehidrasi dan nyeri perut.",
            femaleOnly = true,
        ),
        ContextOption(
            id = CHRONIC_DISEASE,
            title = "Penyakit kronis",
            description = "Diabetes, penyakit jantung, penyakit ginjal kronis, atau gangguan hati.",
        ),
        ContextOption(
            id = IMMUNOCOMPROMISED,
            title = "Daya tahan tubuh rendah",
            description = "Sedang menjalani kemoterapi, terapi imunosupresan, atau kondisi imun rendah.",
        ),
    )

    val alarmSignOptions: List<ContextOption> = listOf(
        ContextOption("DYSPHAGIA", "Sulit atau nyeri saat menelan", "Makanan terasa tersangkut di dada/tenggorokan."),
        ContextOption("WEIGHT_LOSS", "Berat badan turun tanpa sebab jelas", "Penurunan berat badan bermakna dalam beberapa minggu terakhir."),
        ContextOption("RECURRENT_VOMITING", "Muntah berulang terus-menerus", "Sulit menahan makanan atau cairan masuk."),
        ContextOption("EXTREME_PALLOR", "Pucat ekstrem atau sangat lemas", "Disertai pusing seperti akan pingsan."),
        ContextOption("BOWEL_HABIT_CHANGE", "Perubahan pola BAB mendadak", "Perubahan kebiasaan BAB yang baru muncul dan menetap."),
    )

    val drugRiskOptions: List<ContextOption> = listOf(
        ContextOption(
            id = "NSAID_ROUTINE",
            title = "Rutin minum obat antinyeri NSAID",
            description = "Misalnya ibuprofen, asam mefenamat, diklofenak, meloksikam, atau aspirin rutin.",
        ),
        ContextOption(
            id = "RADIATING_BACK_PAIN",
            title = "Nyeri ulu hati menjalar ke punggung",
            description = "Nyeri perut atas terasa tembus atau menjalar hingga punggung.",
        ),
    )
}

@Immutable
data class ScreeningUiState(
    val sessionUuid: String = UUID.randomUUID().toString(),
    val consentAtIso: String = Instant.now().toString(),
    val kb: KnowledgeBase? = null,
    val step: ScreeningStep = ScreeningStep.SUBJECT,
    val subject: ScreeningSubject = ScreeningSubject(),
    val selfProfileSubject: ScreeningSubject = ScreeningSubject(),
    val primaryCategory: String? = null,
    val secondaryCategory: String? = null,
    val inSecondaryPathway: Boolean = false,
    val answers: Map<String, SymptomAnswer> = emptyMap(),
    val redFlagIndex: Int = 0,
    val symptomIndex: Int = 0,
    val durationDays: Int? = null,
    val isVulnerableManual: Boolean = false,
    val hasAlarmSigns: Boolean = false,
    val hasDrugRiskFactor: Boolean = false,
    val hasAllergyHistory: Boolean = false,
    val selectedVulnerableItems: Set<String> = emptySet(),
    val selectedAlarmSigns: Set<String> = emptySet(),
    val selectedDrugRiskItems: Set<String> = emptySet(),
    val selectedTriggers: Set<String> = emptySet(),
    val lastMealTime: String = "",
    val chestOpener: ChestOpenerChoice? = null,
    val painLocation: PainLocationOption? = null,
    val primaryAnsweredSymptomCodes: Set<String> = emptySet(),
    val primaryAskedTriggerCodes: Set<String> = emptySet(),
    val skippedSymptomCodes: Set<String> = emptySet(),
    val showCancelDialog: Boolean = false,
    val isCommitting: Boolean = false,
    val result: HybridScreeningResult? = null,
    val savedServerId: Long? = null,
    val syncedOnline: Boolean = false,
    val syncNotice: String? = null,
) {
    /** Keluhan yang sedang aktif dikerjakan (jalur pertama atau keluhan tambahan). */
    val activeCategory: String?
        get() = if (inSecondaryPathway) secondaryCategory else primaryCategory

    /** Gabungan keluhan utama & tambahan untuk kompatibilitas tampilan & draf. */
    val selectedCategories: Set<String>
        get() = buildSet {
            primaryCategory?.let(::add)
            secondaryCategory?.let(::add)
        }

    /** Semua pemicu efektif E01–E11 (termasuk E11 dari Kondisi Anda). */
    val effectiveTriggers: Set<String>
        get() = if (hasAllergyHistory) selectedTriggers + "E11" else selectedTriggers - "E11"

    /** Daftar red flag G17–G23 terurut sesuai keluhan utama (K10). */
    val redFlags: List<SymptomInfo>
        get() = kb?.let { ClinicalSupplement.redFlagSymptomsFor(it, subject, primaryCategory) }.orEmpty()

    /** Pemicu yang ditampilkan pada layar Pemicu untuk jalur aktif (tidak mengulang pemicu jalur pertama). */
    val activeTriggerOptions: List<TriggerOption>
        get() {
            val cat = activeCategory ?: return emptyList()
            val exclude = if (inSecondaryPathway) primaryAskedTriggerCodes else emptySet()
            return ScreeningPathwayCatalog.triggersForCategory(cat, excludeCodes = exclude)
        }

    /** Apakah input E09 (jam terakhir makan/minum) ditampilkan di layar Pemicu saat ini. */
    val showLastMealInput: Boolean
        get() = activeCategory == ScreeningPathwayCatalog.CAT_ABDOMINAL &&
            (!inSecondaryPathway || primaryCategory != ScreeningPathwayCatalog.CAT_ABDOMINAL)

    /** Rencana pertanyaan gejala jalur aktif dengan gerbang dinamis K10. */
    val activePathwayPlan: PathwayPlan
        get() {
            val loadedKb = kb ?: return PathwayPlan(emptyList(), emptySet())
            val cat = activeCategory ?: return PathwayPlan(emptyList(), emptySet())
            return ScreeningPathwayCatalog.buildPathwayPlan(
                kb = loadedKb,
                category = cat,
                answers = answers,
                chestOpener = chestOpener,
                painLocation = painLocation,
                excludeCodes = if (inSecondaryPathway) primaryAnsweredSymptomCodes else emptySet(),
            )
        }

    val activeSymptomSteps: List<PathwaySymptomStep> get() = activePathwayPlan.activeSteps
    val symptoms: List<SymptomInfo> get() = activeSymptomSteps.map { it.symptom }

    val currentRedFlag: SymptomInfo? get() = redFlags.getOrNull(redFlagIndex)
    val currentSymptomStep: PathwaySymptomStep? get() = activeSymptomSteps.getOrNull(symptomIndex)
    val currentSymptom: SymptomInfo? get() = currentSymptomStep?.symptom

    val currentAnswerType: AnswerType
        get() {
            val code = when (step) {
                ScreeningStep.RED_FLAG -> currentRedFlag?.code
                ScreeningStep.SYMPTOMS -> currentSymptom?.code
                else -> null
            } ?: return AnswerType.YesNo()
            return AnswerTypeCatalog.forSymptom(code)
        }

    /** K6: begitu minimal 1 red flag dijawab Ya, banner 119 & tombol "Lewati sisa pertanyaan" aktif di tiap layar. */
    val hasReportedRedFlag: Boolean
        get() = answers.any { (code, ans) -> code in RED_FLAG_CODES_ALL && ans.asBoolean }

    val effectiveVulnerable: Boolean get() = isVulnerableManual || subject.isVulnerableByAge

    /** 3 tahap progress bar sesuai PRD F-4 & K10: 1 Tanda Bahaya, 2 Informasi Umum, 3 Pemicu & Gejala. */
    val stageNumber: Int
        get() = when (step) {
            ScreeningStep.SUBJECT, ScreeningStep.COMPLAINT, ScreeningStep.RED_FLAG -> 1
            ScreeningStep.CONTEXT -> 2
            ScreeningStep.TRIGGERS,
            ScreeningStep.PATHWAY_OPENER,
            ScreeningStep.SYMPTOMS,
            ScreeningStep.ADDITIONAL_COMPLAINT,
            ScreeningStep.RESULT,
            -> 3
        }

    val progress: Float
        get() {
            val rfCount = redFlags.size.coerceAtLeast(6)
            val symCount = activeSymptomSteps.size.coerceAtLeast(4)
            val total = 2 + rfCount + 3 + symCount + 1
            val done = when (step) {
                ScreeningStep.SUBJECT -> 0
                ScreeningStep.COMPLAINT -> 1
                ScreeningStep.RED_FLAG -> 2 + redFlagIndex
                ScreeningStep.CONTEXT -> 2 + rfCount
                ScreeningStep.TRIGGERS -> 2 + rfCount + 1
                ScreeningStep.PATHWAY_OPENER -> 2 + rfCount + 2
                ScreeningStep.SYMPTOMS -> 2 + rfCount + 3 + symptomIndex
                ScreeningStep.ADDITIONAL_COMPLAINT -> total - 1
                ScreeningStep.RESULT -> total
            }
            return (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }

    companion object {
        internal val RED_FLAG_CODES_ALL = setOf("G17", "G18", "G19", "G20", "G21", "G22", "G23")
    }
}

sealed interface ScreeningEvent {
    data object SelectSelfSubject : ScreeningEvent
    data class SelectFamilySubject(val ageYears: Int, val gender: String) : ScreeningEvent
    data class SelectPrimaryComplaint(val code: String) : ScreeningEvent
    data class ToggleComplaint(val code: String) : ScreeningEvent
    data object ConfirmComplaints : ScreeningEvent
    data class AnswerRedFlag(val yes: Boolean) : ScreeningEvent
    data object SkipRemainingAfterRedFlag : ScreeningEvent
    data class SetDuration(val days: Int?) : ScreeningEvent
    data class SetVulnerableManual(val value: Boolean) : ScreeningEvent
    data class SetAlarmSigns(val value: Boolean) : ScreeningEvent
    data class SetDrugRiskFactor(val value: Boolean) : ScreeningEvent
    data class SetAllergyHistory(val value: Boolean) : ScreeningEvent
    data class ToggleVulnerableItem(val id: String) : ScreeningEvent
    data class ToggleAlarmSign(val id: String) : ScreeningEvent
    data class ToggleDrugRiskItem(val id: String) : ScreeningEvent
    data object ConfirmContext : ScreeningEvent
    data class ToggleTrigger(val code: String) : ScreeningEvent
    data class SetLastMealTime(val value: String) : ScreeningEvent
    data object ConfirmTriggers : ScreeningEvent
    data class SelectChestOpener(val choice: ChestOpenerChoice) : ScreeningEvent
    data class SelectPainLocation(val location: PainLocationOption) : ScreeningEvent
    data object ConfirmPathwayOpener : ScreeningEvent
    data class AnswerSymptom(val option: AnswerOption) : ScreeningEvent
    data object FinishWithoutAdditionalComplaint : ScreeningEvent
    data class SelectAdditionalComplaint(val code: String) : ScreeningEvent
    data object Back : ScreeningEvent
    data object RequestCancel : ScreeningEvent
    data object DismissCancelDialog : ScreeningEvent
    data object SaveDraftAndExit : ScreeningEvent
    data object DiscardDraftAndExit : ScreeningEvent
    data object RetryCommitSync : ScreeningEvent
    data object Restart : ScreeningEvent
}

sealed interface ScreeningEffect {
    data object ExitToHome : ScreeningEffect
}

/**
 * ViewModel Core Screening (S4 → Engine Hybrid+CF K10 → Atomic Room Persistence + Background Sync → S5/S6).
 *
 * Kepatuhan klinis:
 * - K4: Red flag & triase deterministik; CF hanya untuk peringkat dugaan.
 * - K5: Tipe jawaban adaptif (Ya/Tidak, frekuensi, intensitas 3 tingkat, suhu, Bristol 1–7).
 * - K6: Red flag TIDAK menghentikan pertanyaan; banner 119 + tombol "Lewati sisa pertanyaan" muncul di setiap layar.
 * - K7: Hasil S5 & S6 menyertakan dugaan + skor CF dan daftar "Jawaban Anda".
 * - K10: Pilih 1 keluhan utama sebelum red flag, urutan red flag per jalur, pemicu E01–E11,
 *        gerbang gejala, pertanyaan silang G16, dan "Ada keluhan lain?".
 */
class ScreeningViewModel(
    private val loadKnowledgeBase: suspend () -> KnowledgeBase,
    private val loadSelfProfile: suspend () -> Pair<ScreeningSubject, Boolean>,
    private val sessionStore: ScreeningSessionStore,
    private val resumeDraftId: String? = null,
    private val onSyncKnowledgeBase: (suspend () -> Unit)? = null,
    private val savedStateHandle: SavedStateHandle? = null,
) : ViewModel() {

    private data class CommitSnapshot(
        val sessionUuid: String,
        val consentAtIso: String,
        val primaryCategory: String,
        val answersBoolean: Map<String, Boolean>,
        val durationDays: Int,
        val isVulnerable: Boolean,
        val hasAlarmSigns: Boolean,
        val durationSeconds: Int,
        val localResult: HybridScreeningResult,
    )

    private val _uiState = MutableStateFlow(ScreeningUiState())
    val uiState: StateFlow<ScreeningUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<ScreeningEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<ScreeningEffect> = _effects.asSharedFlow()

    private var startedAtEpochMs: Long = System.currentTimeMillis()
    private var evaluator: HybridScreeningEvaluator? = null
    private var lastCommitSnapshot: CommitSnapshot? = null

    init {
        viewModelScope.launch {
            val kb = loadKnowledgeBase()
            evaluator = HybridScreeningEvaluator(kb)
            val (selfSubject, defaultVulnerable) = runCatching { loadSelfProfile() }
                .getOrElse { ScreeningSubject() to false }

            // PERF-04: pulihkan draf aktif secara otomatis bila proses dimatikan sistem (process death).
            val targetDraftId = resumeDraftId ?: savedStateHandle?.get<String>(KEY_ACTIVE_DRAFT_UUID)
            val restored = targetDraftId?.let { sessionStore.loadDraft(it) }
            if (restored != null) {
                startedAtEpochMs = restored.startedAtEpochMs
                val step = runCatching { ScreeningStep.valueOf(restored.stepName) }
                    .getOrDefault(ScreeningStep.COMPLAINT)
                val restoredVulnerable = restored.vulnerableItems.orEmpty()
                val restoredAlarms = restored.alarmSignItems.orEmpty()
                val restoredDrugs = restored.drugRiskItems.orEmpty()
                val primary = restored.primaryCategory ?: restored.selectedCategories.firstOrNull()
                val secondary = restored.secondaryCategory ?: restored.selectedCategories.getOrNull(1)
                val restoredChestOpener = restored.chestOpenerName?.let { name ->
                    runCatching { ChestOpenerChoice.valueOf(name) }.getOrNull()
                }
                val restoredPainLocation = restored.painLocationName?.let { name ->
                    runCatching { PainLocationOption.valueOf(name) }.getOrNull()
                }
                savedStateHandle?.set(KEY_ACTIVE_DRAFT_UUID, restored.sessionUuid)
                _uiState.update {
                    it.copy(
                        sessionUuid = restored.sessionUuid,
                        consentAtIso = restored.consentAtIso,
                        kb = kb,
                        step = if (step == ScreeningStep.RESULT) ScreeningStep.SYMPTOMS else step,
                        subject = restored.subject,
                        selfProfileSubject = selfSubject,
                        primaryCategory = primary,
                        secondaryCategory = secondary,
                        inSecondaryPathway = restored.inSecondaryPathway == true && secondary != null,
                        answers = restored.answers,
                        redFlagIndex = restored.redFlagIndex.coerceAtLeast(0),
                        symptomIndex = restored.symptomIndex.coerceAtLeast(0),
                        durationDays = restored.durationDays,
                        isVulnerableManual = restored.isVulnerable || restoredVulnerable.isNotEmpty(),
                        hasAlarmSigns = restored.hasAlarmSigns || restoredAlarms.isNotEmpty(),
                        hasDrugRiskFactor = restored.hasDrugRiskFactor || restoredDrugs.isNotEmpty(),
                        hasAllergyHistory = restored.hasAllergyHistory == true,
                        selectedVulnerableItems = restoredVulnerable,
                        selectedAlarmSigns = restoredAlarms,
                        selectedDrugRiskItems = restoredDrugs,
                        selectedTriggers = restored.selectedTriggers.orEmpty(),
                        lastMealTime = restored.lastMealTime.orEmpty(),
                        chestOpener = restoredChestOpener,
                        painLocation = restoredPainLocation,
                        primaryAnsweredSymptomCodes = restored.primaryAnsweredSymptomCodes.orEmpty(),
                        primaryAskedTriggerCodes = restored.primaryAskedTriggerCodes.orEmpty(),
                        skippedSymptomCodes = restored.skippedSymptomCodes.orEmpty(),
                    )
                }
            } else {
                startedAtEpochMs = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        kb = kb,
                        subject = selfSubject,
                        selfProfileSubject = selfSubject,
                        isVulnerableManual = defaultVulnerable,
                    )
                }
            }
        }
    }

    fun onEvent(event: ScreeningEvent) {
        when (event) {
            ScreeningEvent.SelectSelfSubject -> {
                val self = _uiState.value.selfProfileSubject
                startedAtEpochMs = System.currentTimeMillis()
                _uiState.update {
                    val sanitizedVulnerable = if (self.gender == "P") it.selectedVulnerableItems
                    else it.selectedVulnerableItems - ContextFactorCatalog.PREGNANT
                    it.copy(
                        subject = self,
                        selectedVulnerableItems = sanitizedVulnerable,
                        step = ScreeningStep.COMPLAINT,
                    )
                }
                autoSaveDraft()
            }

            is ScreeningEvent.SelectFamilySubject -> {
                val age = event.ageYears.coerceIn(0, 120)
                val gender = if (event.gender == "P") "P" else "L"
                val family = ScreeningSubject(
                    isSelf = false,
                    label = "Anggota keluarga / anak",
                    ageYears = age,
                    gender = gender,
                )
                startedAtEpochMs = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        subject = family,
                        isVulnerableManual = false,
                        selectedVulnerableItems = emptySet(),
                        step = ScreeningStep.COMPLAINT,
                    )
                }
                autoSaveDraft()
            }

            is ScreeningEvent.SelectPrimaryComplaint -> selectPrimaryComplaint(event.code)

            is ScreeningEvent.ToggleComplaint -> selectPrimaryComplaint(event.code)

            ScreeningEvent.ConfirmComplaints -> {
                val s = _uiState.value
                if (s.primaryCategory == null) return
                _uiState.update {
                    it.copy(
                        step = ScreeningStep.RED_FLAG,
                        redFlagIndex = 0,
                    )
                }
                autoSaveDraft()
            }

            is ScreeningEvent.AnswerRedFlag -> handleRedFlagAnswer(event.yes)

            ScreeningEvent.SkipRemainingAfterRedFlag -> {
                // K6: hanya diizinkan setelah minimal 1 red flag dilaporkan.
                if (_uiState.value.hasReportedRedFlag) {
                    evaluateAndCommit()
                }
            }

            is ScreeningEvent.SetDuration ->
                _uiState.update { it.copy(durationDays = event.days?.coerceIn(0, 365)) }

            is ScreeningEvent.SetVulnerableManual ->
                _uiState.update {
                    it.copy(
                        isVulnerableManual = event.value,
                        selectedVulnerableItems = if (event.value) it.selectedVulnerableItems else emptySet(),
                    )
                }

            is ScreeningEvent.SetAlarmSigns ->
                _uiState.update {
                    it.copy(
                        hasAlarmSigns = event.value,
                        selectedAlarmSigns = if (event.value) it.selectedAlarmSigns else emptySet(),
                    )
                }

            is ScreeningEvent.SetDrugRiskFactor ->
                _uiState.update {
                    it.copy(
                        hasDrugRiskFactor = event.value,
                        selectedDrugRiskItems = if (event.value) it.selectedDrugRiskItems else emptySet(),
                    )
                }

            is ScreeningEvent.SetAllergyHistory ->
                _uiState.update { it.copy(hasAllergyHistory = event.value) }

            is ScreeningEvent.ToggleVulnerableItem ->
                _uiState.update { s ->
                    val next = if (event.id in s.selectedVulnerableItems) {
                        s.selectedVulnerableItems - event.id
                    } else {
                        s.selectedVulnerableItems + event.id
                    }
                    s.copy(
                        selectedVulnerableItems = next,
                        isVulnerableManual = next.isNotEmpty(),
                    )
                }

            is ScreeningEvent.ToggleAlarmSign ->
                _uiState.update { s ->
                    val next = if (event.id in s.selectedAlarmSigns) {
                        s.selectedAlarmSigns - event.id
                    } else {
                        s.selectedAlarmSigns + event.id
                    }
                    s.copy(
                        selectedAlarmSigns = next,
                        hasAlarmSigns = next.isNotEmpty(),
                    )
                }

            is ScreeningEvent.ToggleDrugRiskItem ->
                _uiState.update { s ->
                    val next = if (event.id in s.selectedDrugRiskItems) {
                        s.selectedDrugRiskItems - event.id
                    } else {
                        s.selectedDrugRiskItems + event.id
                    }
                    s.copy(
                        selectedDrugRiskItems = next,
                        hasDrugRiskFactor = next.isNotEmpty(),
                    )
                }

            ScreeningEvent.ConfirmContext -> {
                if (_uiState.value.durationDays == null) return
                _uiState.update {
                    it.copy(
                        inSecondaryPathway = false,
                        step = ScreeningStep.TRIGGERS,
                    )
                }
                autoSaveDraft()
            }

            is ScreeningEvent.ToggleTrigger ->
                _uiState.update { s ->
                    val next = if (event.code in s.selectedTriggers) {
                        s.selectedTriggers - event.code
                    } else {
                        s.selectedTriggers + event.code
                    }
                    s.copy(selectedTriggers = next)
                }

            is ScreeningEvent.SetLastMealTime ->
                _uiState.update { it.copy(lastMealTime = event.value.take(40)) }

            ScreeningEvent.ConfirmTriggers -> handleConfirmTriggers()

            is ScreeningEvent.SelectChestOpener ->
                _uiState.update { it.copy(chestOpener = event.choice) }

            is ScreeningEvent.SelectPainLocation ->
                _uiState.update { it.copy(painLocation = event.location) }

            ScreeningEvent.ConfirmPathwayOpener -> handleConfirmOpener()

            is ScreeningEvent.AnswerSymptom -> handleSymptomAnswer(event.option)

            ScreeningEvent.FinishWithoutAdditionalComplaint -> evaluateAndCommit()

            is ScreeningEvent.SelectAdditionalComplaint -> handleSelectAdditionalComplaint(event.code)

            ScreeningEvent.Back -> handleBack()

            ScreeningEvent.RequestCancel -> _uiState.update { it.copy(showCancelDialog = true) }
            ScreeningEvent.DismissCancelDialog -> _uiState.update { it.copy(showCancelDialog = false) }

            ScreeningEvent.SaveDraftAndExit -> {
                viewModelScope.launch {
                    val payload = buildDraftPayload(_uiState.value)
                    if (payload != null) sessionStore.saveDraft(payload)
                    _uiState.update { it.copy(showCancelDialog = false) }
                    _effects.tryEmit(ScreeningEffect.ExitToHome)
                }
            }

            ScreeningEvent.DiscardDraftAndExit -> {
                viewModelScope.launch {
                    sessionStore.discardDrafts()
                    savedStateHandle?.remove<String>(KEY_ACTIVE_DRAFT_UUID)
                    _uiState.update { it.copy(showCancelDialog = false) }
                    _effects.tryEmit(ScreeningEffect.ExitToHome)
                }
            }

            ScreeningEvent.RetryCommitSync -> retryCommitSync()

            ScreeningEvent.Restart -> {
                startedAtEpochMs = System.currentTimeMillis()
                lastCommitSnapshot = null
                savedStateHandle?.remove<String>(KEY_ACTIVE_DRAFT_UUID)
                val prev = _uiState.value
                _uiState.value = ScreeningUiState(
                    kb = prev.kb,
                    subject = prev.selfProfileSubject,
                    selfProfileSubject = prev.selfProfileSubject,
                    isVulnerableManual = prev.isVulnerableManual,
                )
            }
        }
    }

    /** K10: Pilih 1 keluhan utama yang paling mengganggu (single-select). */
    private fun selectPrimaryComplaint(code: String) {
        _uiState.update { s ->
            val changed = s.primaryCategory != code
            s.copy(
                primaryCategory = code,
                secondaryCategory = if (s.secondaryCategory == code) null else s.secondaryCategory,
                chestOpener = if (changed && code != ScreeningPathwayCatalog.CAT_CHEST) null else s.chestOpener,
                painLocation = if (changed && code != ScreeningPathwayCatalog.CAT_ABDOMINAL) null else s.painLocation,
            )
        }
    }

    private fun handleRedFlagAnswer(yes: Boolean) {
        val s = _uiState.value
        val q = s.currentRedFlag ?: return
        val answer = SymptomAnswer(
            optionId = if (yes) "yes" else "no",
            rawLabel = if (yes) "Ya" else "Tidak",
            cfUser = if (yes) 1.0 else 0.0,
        )
        val updatedAnswers = s.answers + (q.code to answer)
        // K6: Tidak early-stop! Catat fakta red flag, tampilkan banner 119, lanjut ke soal berikutnya.
        if (s.redFlagIndex + 1 < s.redFlags.size) {
            _uiState.update { it.copy(answers = updatedAnswers, redFlagIndex = s.redFlagIndex + 1) }
        } else {
            _uiState.update { it.copy(answers = updatedAnswers, step = ScreeningStep.CONTEXT) }
        }
        autoSaveDraft()
    }

    private fun handleConfirmTriggers() {
        val s = _uiState.value
        val cat = s.activeCategory ?: return
        val updatedAsked = if (!s.inSecondaryPathway) {
            ScreeningPathwayCatalog.triggersForCategory(cat).map { it.code }.toSet()
        } else {
            s.primaryAskedTriggerCodes
        }

        if (ScreeningPathwayCatalog.hasOpenerStepFor(cat)) {
            _uiState.update {
                it.copy(
                    primaryAskedTriggerCodes = updatedAsked,
                    step = ScreeningStep.PATHWAY_OPENER,
                )
            }
            autoSaveDraft()
            return
        }

        _uiState.update {
            it.copy(
                primaryAskedTriggerCodes = updatedAsked,
                step = ScreeningStep.SYMPTOMS,
                symptomIndex = 0,
            )
        }
        val after = _uiState.value
        if (after.activeSymptomSteps.isEmpty()) {
            finishCurrentPathway()
        } else {
            autoSaveDraft()
        }
    }

    private fun handleConfirmOpener() {
        val s = _uiState.value
        val cat = s.activeCategory ?: return
        val valid = when (cat) {
            ScreeningPathwayCatalog.CAT_CHEST -> s.chestOpener != null
            ScreeningPathwayCatalog.CAT_ABDOMINAL -> s.painLocation != null
            else -> true
        }
        if (!valid) return

        _uiState.update { it.copy(step = ScreeningStep.SYMPTOMS, symptomIndex = 0) }
        if (_uiState.value.activeSymptomSteps.isEmpty()) {
            finishCurrentPathway()
        } else {
            autoSaveDraft()
        }
    }

    private fun handleSymptomAnswer(option: AnswerOption) {
        val s = _uiState.value
        val q = s.currentSymptom ?: return
        val answer = SymptomAnswer(
            optionId = option.id,
            rawLabel = option.label,
            cfUser = option.cfUser,
            isHighFever = option.isHighFever,
        )
        val updatedAnswers = s.answers + (q.code to answer)
        val probeState = s.copy(answers = updatedAnswers)
        val nextPlan = probeState.activePathwayPlan
        val mergedSkipped = (s.skippedSymptomCodes + nextPlan.skippedCodes) - updatedAnswers.keys
        val answeredIdx = nextPlan.activeSteps.indexOfFirst { it.symptom.code == q.code }
        val nextIdx = if (answeredIdx >= 0) answeredIdx + 1 else s.symptomIndex + 1

        if (nextIdx < nextPlan.activeSteps.size) {
            _uiState.update {
                it.copy(
                    answers = updatedAnswers,
                    skippedSymptomCodes = mergedSkipped,
                    symptomIndex = nextIdx,
                )
            }
            autoSaveDraft()
        } else {
            _uiState.update {
                it.copy(
                    answers = updatedAnswers,
                    skippedSymptomCodes = mergedSkipped,
                )
            }
            finishCurrentPathway()
        }
    }

    private fun finishCurrentPathway() {
        val s = _uiState.value
        val plan = s.activePathwayPlan
        val mergedSkipped = (s.skippedSymptomCodes + plan.skippedCodes) - s.answers.keys
        if (!s.inSecondaryPathway) {
            val answeredNonRf = s.answers.keys.filter { it !in ScreeningUiState.RED_FLAG_CODES_ALL }.toSet()
            _uiState.update {
                it.copy(
                    primaryAnsweredSymptomCodes = answeredNonRf,
                    skippedSymptomCodes = mergedSkipped,
                    step = ScreeningStep.ADDITIONAL_COMPLAINT,
                )
            }
            autoSaveDraft()
        } else {
            _uiState.update { it.copy(skippedSymptomCodes = mergedSkipped) }
            evaluateAndCommit()
        }
    }

    private fun handleSelectAdditionalComplaint(code: String) {
        val s = _uiState.value
        if (code == s.primaryCategory) return
        val hasAskedLastMeal = s.primaryCategory == ScreeningPathwayCatalog.CAT_ABDOMINAL
        val needsTriggers = ScreeningPathwayCatalog.hasTriggerStepFor(
            category = code,
            alreadyAskedTriggers = s.primaryAskedTriggerCodes,
            hasAskedLastMeal = hasAskedLastMeal,
        )
        val needsOpener = ScreeningPathwayCatalog.hasOpenerStepFor(code)
        val nextStep = when {
            needsTriggers -> ScreeningStep.TRIGGERS
            needsOpener -> ScreeningStep.PATHWAY_OPENER
            else -> ScreeningStep.SYMPTOMS
        }

        _uiState.update {
            it.copy(
                secondaryCategory = code,
                inSecondaryPathway = true,
                symptomIndex = 0,
                step = nextStep,
            )
        }
        val after = _uiState.value
        if (after.step == ScreeningStep.SYMPTOMS && after.activeSymptomSteps.isEmpty()) {
            evaluateAndCommit()
        } else {
            autoSaveDraft()
        }
    }

    /**
     * Kembali ke langkah sebelumnya: pada RED_FLAG dan SYMPTOMS, jawaban langkah sebelumnya
     * dihapus dari Working Memory agar gerbang & draf tetap akurat.
     */
    private fun handleBack() {
        val s = _uiState.value
        when (s.step) {
            ScreeningStep.SUBJECT -> _effects.tryEmit(ScreeningEffect.ExitToHome)

            ScreeningStep.COMPLAINT -> {
                _uiState.update { it.copy(step = ScreeningStep.SUBJECT) }
            }

            ScreeningStep.RED_FLAG -> {
                if (s.redFlagIndex > 0) {
                    val prevIdx = s.redFlagIndex - 1
                    val prevCode = s.redFlags.getOrNull(prevIdx)?.code
                    _uiState.update {
                        it.copy(
                            redFlagIndex = prevIdx,
                            answers = if (prevCode != null) it.answers - prevCode else it.answers,
                        )
                    }
                    autoSaveDraft()
                } else {
                    _uiState.update { it.copy(step = ScreeningStep.COMPLAINT) }
                    autoSaveDraft()
                }
            }

            ScreeningStep.CONTEXT -> {
                val lastRfIdx = (s.redFlags.size - 1).coerceAtLeast(0)
                val lastRfCode = s.redFlags.getOrNull(lastRfIdx)?.code
                _uiState.update {
                    it.copy(
                        step = ScreeningStep.RED_FLAG,
                        redFlagIndex = lastRfIdx,
                        answers = if (lastRfCode != null) it.answers - lastRfCode else it.answers,
                    )
                }
                autoSaveDraft()
            }

            ScreeningStep.TRIGGERS -> {
                if (s.inSecondaryPathway) {
                    _uiState.update {
                        it.copy(
                            inSecondaryPathway = false,
                            secondaryCategory = null,
                            step = ScreeningStep.ADDITIONAL_COMPLAINT,
                        )
                    }
                } else {
                    _uiState.update { it.copy(step = ScreeningStep.CONTEXT) }
                }
                autoSaveDraft()
            }

            ScreeningStep.PATHWAY_OPENER -> {
                val cat = s.activeCategory
                val cameFromTriggers = !s.inSecondaryPathway || (
                    cat != null && ScreeningPathwayCatalog.hasTriggerStepFor(
                        category = cat,
                        alreadyAskedTriggers = s.primaryAskedTriggerCodes,
                        hasAskedLastMeal = s.primaryCategory == ScreeningPathwayCatalog.CAT_ABDOMINAL,
                    )
                    )
                if (cameFromTriggers) {
                    _uiState.update { it.copy(step = ScreeningStep.TRIGGERS) }
                } else {
                    _uiState.update {
                        it.copy(
                            inSecondaryPathway = false,
                            secondaryCategory = null,
                            step = ScreeningStep.ADDITIONAL_COMPLAINT,
                        )
                    }
                }
                autoSaveDraft()
            }

            ScreeningStep.SYMPTOMS -> {
                if (s.symptomIndex > 0) {
                    val prevIdx = s.symptomIndex - 1
                    val prevCode = s.activeSymptomSteps.getOrNull(prevIdx)?.symptom?.code
                    _uiState.update {
                        it.copy(
                            symptomIndex = prevIdx,
                            answers = if (prevCode != null) it.answers - prevCode else it.answers,
                        )
                    }
                    autoSaveDraft()
                } else {
                    val cat = s.activeCategory
                    val prevStep = when {
                        cat != null && ScreeningPathwayCatalog.hasOpenerStepFor(cat) -> ScreeningStep.PATHWAY_OPENER
                        !s.inSecondaryPathway -> ScreeningStep.TRIGGERS
                        cat != null && ScreeningPathwayCatalog.hasTriggerStepFor(
                            category = cat,
                            alreadyAskedTriggers = s.primaryAskedTriggerCodes,
                            hasAskedLastMeal = s.primaryCategory == ScreeningPathwayCatalog.CAT_ABDOMINAL,
                        ) -> ScreeningStep.TRIGGERS
                        else -> ScreeningStep.ADDITIONAL_COMPLAINT
                    }
                    _uiState.update {
                        if (prevStep == ScreeningStep.ADDITIONAL_COMPLAINT) {
                            it.copy(
                                inSecondaryPathway = false,
                                secondaryCategory = null,
                                step = prevStep,
                            )
                        } else {
                            it.copy(step = prevStep)
                        }
                    }
                    autoSaveDraft()
                }
            }

            ScreeningStep.ADDITIONAL_COMPLAINT -> {
                val primarySteps = s.copy(inSecondaryPathway = false).activeSymptomSteps
                if (primarySteps.isNotEmpty()) {
                    val lastIdx = primarySteps.lastIndex
                    val lastCode = primarySteps[lastIdx].symptom.code
                    _uiState.update {
                        it.copy(
                            inSecondaryPathway = false,
                            secondaryCategory = null,
                            step = ScreeningStep.SYMPTOMS,
                            symptomIndex = lastIdx,
                            answers = it.answers - lastCode,
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            inSecondaryPathway = false,
                            secondaryCategory = null,
                            step = ScreeningStep.TRIGGERS,
                        )
                    }
                }
                autoSaveDraft()
            }

            ScreeningStep.RESULT -> _effects.tryEmit(ScreeningEffect.ExitToHome)
        }
    }

    private fun evaluateAndCommit() {
        val s = _uiState.value
        val eval = evaluator ?: s.kb?.let(::HybridScreeningEvaluator) ?: return
        val durationSeconds = ((System.currentTimeMillis() - startedAtEpochMs) / 1000L).toInt().coerceAtLeast(1)
        val input = HybridScreeningInput(
            answers = s.answers,
            durationDays = s.durationDays ?: 0,
            isVulnerable = s.effectiveVulnerable,
            hasAlarmSigns = s.hasAlarmSigns,
            hasDrugRiskFactor = s.hasDrugRiskFactor,
            subject = s.subject,
            triggers = s.effectiveTriggers,
            lastMealTime = s.lastMealTime.takeIf { it.isNotBlank() },
            painLocation = s.painLocation?.label,
            skippedSymptomCodes = s.skippedSymptomCodes - s.answers.keys,
            primaryCategory = s.primaryCategory,
            secondaryCategory = s.secondaryCategory,
        )
        val result = eval.evaluate(input)
        _uiState.update {
            it.copy(
                result = result,
                step = ScreeningStep.RESULT,
                isCommitting = true,
            )
        }

        val primaryCategory = s.primaryCategory ?: "ABDOMINAL_PAIN"
        val snapshot = CommitSnapshot(
            sessionUuid = s.sessionUuid,
            consentAtIso = s.consentAtIso,
            primaryCategory = primaryCategory,
            answersBoolean = input.toBooleanAnswers(),
            durationDays = input.durationDays,
            isVulnerable = s.effectiveVulnerable,
            hasAlarmSigns = s.hasAlarmSigns,
            durationSeconds = durationSeconds,
            localResult = result,
        )
        lastCommitSnapshot = snapshot
        savedStateHandle?.remove<String>(KEY_ACTIVE_DRAFT_UUID)

        // Transaksi atomik Room (< 20 ms) + jadwal FollowUpReminderWorker + Background Sync non-blocking.
        viewModelScope.launch {
            commitSnapshot(snapshot)
        }
    }

    /** FUNC-04: coba kirim ulang sesi idempoten (clientUuid sama) dari layar hasil S6 saat koneksi kembali. */
    private fun retryCommitSync() {
        val state = _uiState.value
        val snapshot = lastCommitSnapshot ?: return
        if (state.syncedOnline || state.isCommitting) return
        _uiState.update { it.copy(isCommitting = true, syncNotice = "Menyinkronkan hasil ke server…") }
        viewModelScope.launch {
            commitSnapshot(snapshot)
        }
    }

    private suspend fun commitSnapshot(snapshot: CommitSnapshot) {
        val outcome = runCatching {
            sessionStore.commitFinalSession(
                sessionUuid = snapshot.sessionUuid,
                consentAtIso = snapshot.consentAtIso,
                primaryCategory = snapshot.primaryCategory,
                answersBoolean = snapshot.answersBoolean,
                durationDays = snapshot.durationDays,
                isVulnerable = snapshot.isVulnerable,
                hasAlarmSigns = snapshot.hasAlarmSigns,
                durationSeconds = snapshot.durationSeconds,
                result = snapshot.localResult,
            )
        }.getOrNull()

        val result = snapshot.localResult
        val server = outcome?.serverResult
        // FUNC-02 (K9): bila server menilai ulang dengan KB lebih baru & memberi triase/dugaan berbeda,
        // hasil server yang otoritatif ditampilkan dan KB perangkat disinkronkan otomatis.
        val serverChanged = server != null && (
            server.triageCode != result.triageCode ||
                (server.primarySuspected?.code != null && server.primarySuspected.code != result.primarySuspected?.code)
            )
        val finalResult = if (serverChanged) result.copy(baseResult = server) else result
        val finalNotice = if (serverChanged) {
            "Basis pengetahuan server lebih baru (v${server.kbVersion}) dan memberi tingkat triase/dugaan berbeda. " +
                "Hasil di atas sudah diperbarui mengikuti penilaian server — ikuti hasil ini."
        } else {
            outcome?.notice
        }

        _uiState.update {
            it.copy(
                isCommitting = false,
                result = finalResult,
                savedServerId = outcome?.serverId,
                syncedOnline = outcome?.syncedOnline ?: false,
                syncNotice = finalNotice,
            )
        }

        if (server != null && server.kbVersion > result.kbVersion) {
            runCatching {
                onSyncKnowledgeBase?.invoke()
                val latestKb = loadKnowledgeBase()
                evaluator = HybridScreeningEvaluator(latestKb)
                _uiState.update { it.copy(kb = latestKb) }
            }
        }
    }

    private fun autoSaveDraft() {
        val payload = buildDraftPayload(_uiState.value) ?: return
        savedStateHandle?.set(KEY_ACTIVE_DRAFT_UUID, payload.sessionUuid)
        viewModelScope.launch {
            runCatching { sessionStore.saveDraft(payload) }
        }
    }

    private fun buildDraftPayload(s: ScreeningUiState): ScreeningDraftPayload? {
        if (s.step == ScreeningStep.SUBJECT || s.step == ScreeningStep.RESULT) return null
        return ScreeningDraftPayload(
            sessionUuid = s.sessionUuid,
            consentAtIso = s.consentAtIso,
            stepName = s.step.name,
            subject = s.subject,
            selectedCategories = s.selectedCategories.toList(),
            redFlagIndex = s.redFlagIndex,
            symptomIndex = s.symptomIndex,
            durationDays = s.durationDays,
            isVulnerable = s.isVulnerableManual,
            hasAlarmSigns = s.hasAlarmSigns,
            hasDrugRiskFactor = s.hasDrugRiskFactor,
            answers = s.answers,
            startedAtEpochMs = startedAtEpochMs,
            vulnerableItems = s.selectedVulnerableItems.takeIf { it.isNotEmpty() },
            alarmSignItems = s.selectedAlarmSigns.takeIf { it.isNotEmpty() },
            drugRiskItems = s.selectedDrugRiskItems.takeIf { it.isNotEmpty() },
            primaryCategory = s.primaryCategory,
            secondaryCategory = s.secondaryCategory,
            inSecondaryPathway = s.inSecondaryPathway,
            selectedTriggers = s.selectedTriggers.takeIf { it.isNotEmpty() },
            hasAllergyHistory = s.hasAllergyHistory,
            lastMealTime = s.lastMealTime.takeIf { it.isNotBlank() },
            chestOpenerName = s.chestOpener?.name,
            painLocationName = s.painLocation?.name,
            primaryAnsweredSymptomCodes = s.primaryAnsweredSymptomCodes.takeIf { it.isNotEmpty() },
            primaryAskedTriggerCodes = s.primaryAskedTriggerCodes.takeIf { it.isNotEmpty() },
            skippedSymptomCodes = s.skippedSymptomCodes.takeIf { it.isNotEmpty() },
        )
    }

    companion object {
        const val KEY_ACTIVE_DRAFT_UUID = "active_draft_uuid"
    }
}
