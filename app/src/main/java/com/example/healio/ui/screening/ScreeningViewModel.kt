package com.example.healio.ui.screening

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healio.AppContainer
import com.example.healio.data.repository.ScreeningDraftPayload
import com.example.healio.data.repository.ScreeningSessionStore
import com.example.healio.domain.engine.AnswerOption
import com.example.healio.domain.engine.AnswerType
import com.example.healio.domain.engine.AnswerTypeCatalog
import com.example.healio.domain.engine.ClinicalSupplement
import com.example.healio.domain.engine.HybridScreeningEvaluator
import com.example.healio.domain.engine.HybridScreeningInput
import com.example.healio.domain.engine.HybridScreeningResult
import com.example.healio.domain.engine.PainLocationOption
import com.example.healio.domain.engine.PathwayPlan
import com.example.healio.domain.engine.PathwayRiskItem
import com.example.healio.domain.engine.PathwaySymptomStep
import com.example.healio.domain.engine.RiskBucket
import com.example.healio.domain.engine.ScreeningPathwayCatalog
import com.example.healio.domain.engine.ScreeningSubject
import com.example.healio.domain.engine.SymptomAnswer
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.domain.model.QuickChip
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
 * Alur Core Screening ringkas & berbasis bukti klinis sesuai Keputusan K13 (4 tahap):
 * 1. COMPLAINT (Subjek Diri Sendiri/Keluarga + Pilih 1 Keluhan Utama)
 * 2. RED_FLAG (1 Layar Fokus Cek Tanda Bahaya G17–G23, urut jalur, tombol penyangkalan eksplisit)
 * 3. PATHWAY_OPENER (khusus Jalur D: Peta Lokasi Nyeri) → SYMPTOMS (3–5 gejala inti + gerbang + silang G16)
 * 4. CONTEXT (1 Layar Durasi F01 & Risiko Penentu Triase dinamis per jalur + opsi opsional Keluhan Lain)
 * → RESULT (S5 IGD T1 / S6 Hasil Triase T2/T3/R20).
 */
enum class ScreeningStep {
    COMPLAINT,
    RED_FLAG,
    PATHWAY_OPENER,
    SYMPTOMS,
    CONTEXT,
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

/** Opsi ringkas kelompok rentan F02 di Langkah 4 (usia <5 / >=60 otomatis dari profil). */
object ContextFactorCatalog {
    const val PREGNANT = "PREGNANT"
    const val CHRONIC_OR_IMMUNO = "CHRONIC_OR_IMMUNO"
    // Konstanta lama dipertahankan untuk kompatibilitas draf Room & tes sebelumnya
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
            id = CHRONIC_OR_IMMUNO,
            title = "Penyakit kronis berat atau daya tahan tubuh rendah",
            description = "Diabetes, penyakit jantung, ginjal, hati, atau sedang menjalani kemoterapi / terapi imunosupresan.",
        ),
    )
}

@Immutable
data class ScreeningUiState(
    val sessionUuid: String = UUID.randomUUID().toString(),
    val consentAtIso: String = Instant.now().toString(),
    val kb: KnowledgeBase? = null,
    val step: ScreeningStep = ScreeningStep.COMPLAINT,
    val subject: ScreeningSubject = ScreeningSubject(),
    val selfProfileSubject: ScreeningSubject = ScreeningSubject(),
    val selfDefaultVulnerable: Boolean = false,
    val selfAllergyNote: String? = null,
    val primaryCategory: String? = null,
    val secondaryCategory: String? = null,
    val inSecondaryPathway: Boolean = false,
    val answers: Map<String, SymptomAnswer> = emptyMap(),
    val selectedRedFlags: Set<String> = emptySet(),
    val symptomIndex: Int = 0,
    val durationDays: Int? = null,
    val isVulnerableManual: Boolean = false,
    val hasAlarmSigns: Boolean = false,
    val hasDrugRiskFactor: Boolean = false,
    val hasAllergyHistory: Boolean = false,
    val allergyNote: String? = null,
    val selectedVulnerableItems: Set<String> = emptySet(),
    val selectedRiskItemIds: Set<String> = emptySet(),
    val selectedTriggers: Set<String> = emptySet(),
    val lastMealTime: String = "",
    val painLocation: PainLocationOption? = null,
    val primaryAnsweredSymptomCodes: Set<String> = emptySet(),
    val skippedSymptomCodes: Set<String> = emptySet(),
    val showCancelDialog: Boolean = false,
    val isCommitting: Boolean = false,
    val result: HybridScreeningResult? = null,
    val savedServerId: Long? = null,
    val syncedOnline: Boolean = false,
    val syncNotice: String? = null,
) {
    /** Keluhan yang sedang aktif dikerjakan (jalur pertama atau keluhan tambahan opsional). */
    val activeCategory: String?
        get() = if (inSecondaryPathway) secondaryCategory else primaryCategory

    val selectedCategories: Set<String>
        get() = buildSet {
            primaryCategory?.let(::add)
            secondaryCategory?.let(::add)
        }

    /** Semua pemicu efektif (E02, E05, E08, E10, serta E11 bila punya riwayat alergi). */
    val effectiveTriggers: Set<String>
        get() = if (hasAllergyHistory) selectedTriggers + "E11" else selectedTriggers - "E11"

    /** Daftar red flag G17–G23 terurut sesuai keluhan utama (data-driven KB v2 + fallback K13). */
    val redFlags: List<SymptomInfo>
        get() = kb?.let { ClinicalSupplement.redFlagSymptomsFor(it, subject, primaryCategory) }.orEmpty()

    /** Chip durasi F01 cepat khusus jalur aktif. */
    val durationChips: List<QuickChip>
        get() = ScreeningPathwayCatalog.durationChipsFor(kb, primaryCategory)

    /** Daftar 2-4 risiko penentu triase terfokus untuk jalur aktif (gabungan primary + secondary bila ada; data-driven KB v2). */
    val activeRiskItems: List<PathwayRiskItem>
        get() {
            val primary = ScreeningPathwayCatalog.riskItemsForCategory(primaryCategory, kb = kb)
            val secondary = secondaryCategory?.let { sec ->
                ScreeningPathwayCatalog.riskItemsForCategory(sec, excludeIds = primary.map { it.id }.toSet(), kb = kb)
            }.orEmpty()
            return primary + secondary
        }

    /** E09 (jam terakhir makan/minum) hanya tampil saat relevan IGD: Jalur D nyeri RLQ, G16 Ya, atau ada red flag. */
    val showLastMealInput: Boolean
        get() = hasReportedRedFlag ||
            answers["G16"]?.asBoolean == true ||
            (primaryCategory == ScreeningPathwayCatalog.CAT_ABDOMINAL && painLocation == PainLocationOption.RLQ) ||
            (secondaryCategory == ScreeningPathwayCatalog.CAT_ABDOMINAL && painLocation == PainLocationOption.RLQ)

    /** Rencana pertanyaan gejala jalur aktif dengan gerbang dinamis K13 (data-driven KB v2 + fallback K13). */
    val activePathwayPlan: PathwayPlan
        get() {
            val loadedKb = kb ?: return PathwayPlan(emptyList(), emptySet())
            val cat = activeCategory ?: return PathwayPlan(emptyList(), emptySet())
            return ScreeningPathwayCatalog.buildPathwayPlan(
                kb = loadedKb,
                category = cat,
                answers = answers,
                painLocation = painLocation,
                excludeCodes = if (inSecondaryPathway) primaryAnsweredSymptomCodes else emptySet(),
            )
        }

    val activeSymptomSteps: List<PathwaySymptomStep> get() = activePathwayPlan.activeSteps
    val symptoms: List<SymptomInfo> get() = activeSymptomSteps.map { it.symptom }
    val currentSymptomStep: PathwaySymptomStep? get() = activeSymptomSteps.getOrNull(symptomIndex)
    val currentSymptom: SymptomInfo? get() = currentSymptomStep?.symptom

    /** Tipe jawaban adaptif (K5 + data-driven KB v2 dari Ahli Pakar). */
    val currentAnswerType: AnswerType
        get() = when (step) {
            ScreeningStep.SYMPTOMS -> AnswerTypeCatalog.forSymptom(currentSymptom)
            else -> AnswerType.YesNo()
        }

    /** K6: begitu minimal 1 red flag dicentang/dilaporkan (termasuk red flag baru KB v2), banner 119 langsung aktif. */
    val hasReportedRedFlag: Boolean
        get() = selectedRedFlags.isNotEmpty() ||
            answers.any { (code, ans) -> code in RED_FLAG_CODES_ALL && ans.asBoolean } ||
            kb?.symptoms?.any { it.isRedFlag && answers[it.code]?.asBoolean == true } == true

    val effectiveVulnerable: Boolean get() = isVulnerableManual || subject.isVulnerableByAge

    /** 4 tahap progress bar ringkas sesuai K13: 1 Keluhan, 2 Tanda Bahaya, 3 Gejala Inti, 4 Durasi & Risiko. */
    val stageNumber: Int
        get() = when (step) {
            ScreeningStep.COMPLAINT -> 1
            ScreeningStep.RED_FLAG -> 2
            ScreeningStep.PATHWAY_OPENER, ScreeningStep.SYMPTOMS, ScreeningStep.ADDITIONAL_COMPLAINT -> 3
            ScreeningStep.CONTEXT, ScreeningStep.RESULT -> 4
        }

    val progress: Float
        get() {
            val symCount = activeSymptomSteps.size.coerceAtLeast(3)
            val openerOffset = if (primaryCategory == ScreeningPathwayCatalog.CAT_ABDOMINAL) 1 else 0
            val total = 2 + openerOffset + symCount + 1
            val done = when (step) {
                ScreeningStep.COMPLAINT -> 0
                ScreeningStep.RED_FLAG -> 1
                ScreeningStep.PATHWAY_OPENER -> 2
                ScreeningStep.SYMPTOMS -> 2 + openerOffset + symptomIndex
                ScreeningStep.CONTEXT -> total - 1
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
    data object ConfirmComplaints : ScreeningEvent
    data class ToggleRedFlag(val code: String) : ScreeningEvent
    data object ConfirmRedFlags : ScreeningEvent
    data object SkipRemainingAfterRedFlag : ScreeningEvent
    data class SelectPainLocation(val location: PainLocationOption) : ScreeningEvent
    data object ConfirmPathwayOpener : ScreeningEvent
    data class AnswerSymptom(val option: AnswerOption) : ScreeningEvent
    data class SetDuration(val days: Int?) : ScreeningEvent
    data class SetVulnerableManual(val value: Boolean) : ScreeningEvent
    data class ToggleVulnerableItem(val id: String) : ScreeningEvent
    data class ToggleRiskItem(val item: PathwayRiskItem) : ScreeningEvent
    data class SetAllergyHistory(val value: Boolean) : ScreeningEvent
    data class SetLastMealTime(val value: String) : ScreeningEvent
    data object ConfirmContextAndEvaluate : ScreeningEvent
    data object OpenAdditionalComplaint : ScreeningEvent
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
 * ViewModel Core Screening (K4, K5, K6, K7, K13):
 * - 4 tahap ringkas (~45–90 detik), sensitivitas Red Flag 100%, data-driven terhadap KB v2.
 * - T38: otomatis mengisi E11 dari riwayat alergi profil pasien (untuk subjek "Diri sendiri").
 */
class ScreeningViewModel(
    private val loadKnowledgeBase: suspend () -> KnowledgeBase,
    private val loadSelfProfile: suspend () -> AppContainer.SelfProfileDefaults,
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
        val skippedAfterRedFlag: Boolean,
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
            val selfDefaults = runCatching { loadSelfProfile() }
                .getOrElse { AppContainer.SelfProfileDefaults() }

            val targetDraftId = resumeDraftId ?: savedStateHandle?.get<String>(KEY_ACTIVE_DRAFT_UUID)
            val restored = targetDraftId?.let { sessionStore.loadDraft(it) }
            if (restored != null) {
                startedAtEpochMs = restored.startedAtEpochMs
                val step = mapRestoredStep(restored.stepName)
                val restoredVulnerable = restored.vulnerableItems.orEmpty()
                val restoredRiskIds = restored.selectedRiskItemIds.orEmpty()
                val primary = restored.primaryCategory ?: restored.selectedCategories.firstOrNull()
                val secondary = restored.secondaryCategory ?: restored.selectedCategories.getOrNull(1)
                val restoredPainLocation = restored.painLocationName?.let { name ->
                    runCatching { PainLocationOption.valueOf(name) }.getOrNull()
                }
                val restoredRedFlags = restored.answers
                    .filter { (code, ans) -> code in ScreeningUiState.RED_FLAG_CODES_ALL && ans.asBoolean }
                    .keys
                savedStateHandle?.set(KEY_ACTIVE_DRAFT_UUID, restored.sessionUuid)
                _uiState.update {
                    it.copy(
                        sessionUuid = restored.sessionUuid,
                        consentAtIso = restored.consentAtIso,
                        kb = kb,
                        step = step,
                        subject = restored.subject,
                        selfProfileSubject = selfDefaults.subject,
                        selfDefaultVulnerable = selfDefaults.isVulnerableManual,
                        selfAllergyNote = selfDefaults.allergyNote,
                        primaryCategory = primary,
                        secondaryCategory = secondary,
                        inSecondaryPathway = restored.inSecondaryPathway == true && secondary != null,
                        answers = restored.answers,
                        selectedRedFlags = restoredRedFlags,
                        symptomIndex = restored.symptomIndex.coerceAtLeast(0),
                        durationDays = restored.durationDays,
                        isVulnerableManual = restored.isVulnerable || restoredVulnerable.isNotEmpty(),
                        hasAlarmSigns = restored.hasAlarmSigns || !restored.alarmSignItems.isNullOrEmpty(),
                        hasDrugRiskFactor = restored.hasDrugRiskFactor || !restored.drugRiskItems.isNullOrEmpty(),
                        hasAllergyHistory = restored.hasAllergyHistory ?: (!restored.allergyNote.isNullOrBlank()),
                        allergyNote = restored.allergyNote ?: if (restored.subject.isSelf) selfDefaults.allergyNote else null,
                        selectedVulnerableItems = restoredVulnerable,
                        selectedRiskItemIds = restoredRiskIds,
                        selectedTriggers = restored.selectedTriggers.orEmpty(),
                        lastMealTime = restored.lastMealTime.orEmpty(),
                        painLocation = restoredPainLocation,
                        primaryAnsweredSymptomCodes = restored.primaryAnsweredSymptomCodes.orEmpty(),
                        skippedSymptomCodes = restored.skippedSymptomCodes.orEmpty(),
                    )
                }
            } else {
                startedAtEpochMs = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        kb = kb,
                        subject = selfDefaults.subject,
                        selfProfileSubject = selfDefaults.subject,
                        selfDefaultVulnerable = selfDefaults.isVulnerableManual,
                        selfAllergyNote = selfDefaults.allergyNote,
                        isVulnerableManual = selfDefaults.isVulnerableManual,
                        hasAllergyHistory = !selfDefaults.allergyNote.isNullOrBlank(),
                        allergyNote = selfDefaults.allergyNote,
                    )
                }
            }
        }
    }

    private fun mapRestoredStep(raw: String): ScreeningStep = when (raw) {
        "SUBJECT" -> ScreeningStep.COMPLAINT
        "TRIGGERS" -> ScreeningStep.CONTEXT
        "RESULT" -> ScreeningStep.CONTEXT
        else -> runCatching { ScreeningStep.valueOf(raw) }.getOrDefault(ScreeningStep.COMPLAINT)
    }

    fun onEvent(event: ScreeningEvent) {
        when (event) {
            ScreeningEvent.SelectSelfSubject -> {
                _uiState.update { s ->
                    val self = s.selfProfileSubject
                    val sanitizedVulnerable = if (self.isReproductiveFemale) s.selectedVulnerableItems
                    else s.selectedVulnerableItems - ContextFactorCatalog.PREGNANT
                    s.copy(
                        subject = self,
                        isVulnerableManual = s.selfDefaultVulnerable || sanitizedVulnerable.isNotEmpty(),
                        selectedVulnerableItems = sanitizedVulnerable,
                        hasAllergyHistory = !s.selfAllergyNote.isNullOrBlank(),
                        allergyNote = s.selfAllergyNote,
                    )
                }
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
                _uiState.update {
                    it.copy(
                        subject = family,
                        isVulnerableManual = false,
                        selectedVulnerableItems = emptySet(),
                        hasAllergyHistory = false,
                        allergyNote = null,
                    )
                }
            }

            is ScreeningEvent.SelectPrimaryComplaint -> selectPrimaryComplaint(event.code)

            ScreeningEvent.ConfirmComplaints -> {
                val s = _uiState.value
                if (s.primaryCategory == null) return
                startedAtEpochMs = System.currentTimeMillis()
                _uiState.update { it.copy(step = ScreeningStep.RED_FLAG) }
                autoSaveDraft()
            }

            is ScreeningEvent.ToggleRedFlag -> handleToggleRedFlag(event.code)

            ScreeningEvent.ConfirmRedFlags -> handleConfirmRedFlags()

            ScreeningEvent.SkipRemainingAfterRedFlag -> {
                val s = _uiState.value
                if (!s.hasReportedRedFlag) return
                recordCurrentRedFlagAnswers()
                evaluateAndCommit(skippedAfterRedFlag = true)
            }

            is ScreeningEvent.SelectPainLocation ->
                _uiState.update { it.copy(painLocation = event.location) }

            ScreeningEvent.ConfirmPathwayOpener -> handleConfirmOpener()

            is ScreeningEvent.AnswerSymptom -> handleSymptomAnswer(event.option)

            is ScreeningEvent.SetDuration ->
                _uiState.update { it.copy(durationDays = event.days?.coerceIn(0, 365)) }

            is ScreeningEvent.SetVulnerableManual ->
                _uiState.update {
                    it.copy(
                        isVulnerableManual = event.value,
                        selectedVulnerableItems = if (event.value) it.selectedVulnerableItems else emptySet(),
                    )
                }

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

            is ScreeningEvent.ToggleRiskItem -> handleToggleRiskItem(event.item)

            is ScreeningEvent.SetAllergyHistory ->
                _uiState.update { it.copy(hasAllergyHistory = event.value) }

            is ScreeningEvent.SetLastMealTime ->
                _uiState.update { it.copy(lastMealTime = event.value.take(40)) }

            ScreeningEvent.ConfirmContextAndEvaluate -> {
                if (_uiState.value.durationDays == null) return
                evaluateAndCommit()
            }

            ScreeningEvent.OpenAdditionalComplaint -> {
                _uiState.update { it.copy(step = ScreeningStep.ADDITIONAL_COMPLAINT) }
                autoSaveDraft()
            }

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
                    selfDefaultVulnerable = prev.selfDefaultVulnerable,
                    selfAllergyNote = prev.selfAllergyNote,
                    isVulnerableManual = prev.selfDefaultVulnerable,
                    hasAllergyHistory = !prev.selfAllergyNote.isNullOrBlank(),
                    allergyNote = prev.selfAllergyNote,
                )
            }
        }
    }

    private fun selectPrimaryComplaint(code: String) {
        _uiState.update { s ->
            val changed = s.primaryCategory != code
            s.copy(
                primaryCategory = code,
                secondaryCategory = if (s.secondaryCategory == code) null else s.secondaryCategory,
                painLocation = if (changed && code != ScreeningPathwayCatalog.CAT_ABDOMINAL) null else s.painLocation,
            )
        }
    }

    /** K13 + K6: centang/batal tanda bahaya di 1 Layar Fokus; banner 119 langsung aktif saat >= 1 dicentang. */
    private fun handleToggleRedFlag(code: String) {
        _uiState.update { s ->
            val nextSet = if (code in s.selectedRedFlags) s.selectedRedFlags - code else s.selectedRedFlags + code
            val updatedAnswers = if (code in nextSet) {
                s.answers + (code to SymptomAnswer("yes", "Ya", 1.0))
            } else {
                s.answers - code
            }
            s.copy(selectedRedFlags = nextSet, answers = updatedAnswers)
        }
        autoSaveDraft()
    }

    private fun recordCurrentRedFlagAnswers() {
        _uiState.update { s ->
            val rfEntries = s.redFlags.associate { rf ->
                val isYes = rf.code in s.selectedRedFlags
                rf.code to SymptomAnswer(
                    optionId = if (isYes) "yes" else "no",
                    rawLabel = if (isYes) "Ya" else "Tidak",
                    cfUser = if (isYes) 1.0 else 0.0,
                )
            }
            s.copy(answers = s.answers + rfEntries)
        }
    }

    private fun handleConfirmRedFlags() {
        recordCurrentRedFlagAnswers()
        val s = _uiState.value
        val cat = s.activeCategory ?: return
        if (ScreeningPathwayCatalog.hasOpenerStepFor(cat)) {
            _uiState.update { it.copy(step = ScreeningStep.PATHWAY_OPENER) }
            autoSaveDraft()
            return
        }
        _uiState.update { it.copy(step = ScreeningStep.SYMPTOMS, symptomIndex = 0) }
        if (_uiState.value.activeSymptomSteps.isEmpty()) {
            _uiState.update { it.copy(step = ScreeningStep.CONTEXT) }
        }
        autoSaveDraft()
    }

    private fun handleConfirmOpener() {
        val s = _uiState.value
        if (s.activeCategory == ScreeningPathwayCatalog.CAT_ABDOMINAL && s.painLocation == null) return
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
                    step = ScreeningStep.CONTEXT,
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    skippedSymptomCodes = mergedSkipped,
                    step = ScreeningStep.CONTEXT,
                )
            }
        }
        autoSaveDraft()
    }

    private fun handleToggleRiskItem(item: PathwayRiskItem) {
        _uiState.update { s ->
            val nextIds = if (item.id in s.selectedRiskItemIds) {
                s.selectedRiskItemIds - item.id
            } else {
                s.selectedRiskItemIds + item.id
            }
            val selectedItems = s.activeRiskItems.filter { it.id in nextIds }
            val hasAlarm = selectedItems.any { it.bucket == RiskBucket.ALARM_F03 }
            val hasDrug = selectedItems.any { it.bucket == RiskBucket.DRUG_RISK_F04 }
            val triggerCodes = selectedItems
                .filter { it.bucket == RiskBucket.TRIGGER_E }
                .mapNotNull { it.triggerCode }
                .toSet()
            s.copy(
                selectedRiskItemIds = nextIds,
                hasAlarmSigns = hasAlarm,
                hasDrugRiskFactor = hasDrug,
                selectedTriggers = triggerCodes,
            )
        }
    }

    private fun handleSelectAdditionalComplaint(code: String) {
        val s = _uiState.value
        if (code == s.primaryCategory) return
        val needsOpener = ScreeningPathwayCatalog.hasOpenerStepFor(code)
        val nextStep = if (needsOpener) ScreeningStep.PATHWAY_OPENER else ScreeningStep.SYMPTOMS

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
            _uiState.update { it.copy(step = ScreeningStep.CONTEXT) }
        }
        autoSaveDraft()
    }

    private fun handleBack() {
        val s = _uiState.value
        when (s.step) {
            ScreeningStep.COMPLAINT -> _effects.tryEmit(ScreeningEffect.ExitToHome)

            ScreeningStep.RED_FLAG -> {
                _uiState.update { it.copy(step = ScreeningStep.COMPLAINT) }
                autoSaveDraft()
            }

            ScreeningStep.PATHWAY_OPENER -> {
                if (s.inSecondaryPathway) {
                    _uiState.update {
                        it.copy(
                            inSecondaryPathway = false,
                            secondaryCategory = null,
                            step = ScreeningStep.ADDITIONAL_COMPLAINT,
                        )
                    }
                } else {
                    _uiState.update { it.copy(step = ScreeningStep.RED_FLAG) }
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
                    when {
                        cat != null && ScreeningPathwayCatalog.hasOpenerStepFor(cat) ->
                            _uiState.update { it.copy(step = ScreeningStep.PATHWAY_OPENER) }
                        s.inSecondaryPathway ->
                            _uiState.update {
                                it.copy(
                                    inSecondaryPathway = false,
                                    secondaryCategory = null,
                                    step = ScreeningStep.ADDITIONAL_COMPLAINT,
                                )
                            }
                        else -> _uiState.update { it.copy(step = ScreeningStep.RED_FLAG) }
                    }
                    autoSaveDraft()
                }
            }

            ScreeningStep.CONTEXT -> {
                val steps = s.activeSymptomSteps
                if (steps.isNotEmpty()) {
                    val lastIdx = steps.lastIndex
                    val lastCode = steps[lastIdx].symptom.code
                    _uiState.update {
                        it.copy(
                            step = ScreeningStep.SYMPTOMS,
                            symptomIndex = lastIdx,
                            answers = it.answers - lastCode,
                        )
                    }
                } else {
                    _uiState.update { it.copy(step = ScreeningStep.RED_FLAG) }
                }
                autoSaveDraft()
            }

            ScreeningStep.ADDITIONAL_COMPLAINT -> {
                _uiState.update {
                    it.copy(
                        inSecondaryPathway = false,
                        step = ScreeningStep.CONTEXT,
                    )
                }
                autoSaveDraft()
            }

            ScreeningStep.RESULT -> _effects.tryEmit(ScreeningEffect.ExitToHome)
        }
    }

    private fun evaluateAndCommit(skippedAfterRedFlag: Boolean = false) {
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
            allergyNote = s.allergyNote?.takeIf { it.isNotBlank() },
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
            skippedAfterRedFlag = skippedAfterRedFlag,
        )
        lastCommitSnapshot = snapshot
        savedStateHandle?.remove<String>(KEY_ACTIVE_DRAFT_UUID)

        viewModelScope.launch {
            commitSnapshot(snapshot)
        }
    }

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
                skippedAfterRedFlag = snapshot.skippedAfterRedFlag,
            )
        }.getOrNull()

        val result = snapshot.localResult
        val server = outcome?.serverResult
        val serverChanged = server != null && (
            server.triageCode != result.triageCode ||
                (server.primarySuspected?.code != null && server.primarySuspected.code != result.primarySuspected?.code)
            )
        val finalResult = if (serverChanged) result.copy(baseResult = server) else result
        val finalNotice = if (serverChanged) {
            "Basis pengetahuan server lebih baru (v${server.kbVersion}) dan memberi tingkat triase/dugaan berbeda. " +
                "Hasil di atas sudah diperbarui mengikuti penilaian server, ikuti hasil ini."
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
        if ((s.step == ScreeningStep.COMPLAINT && s.primaryCategory == null) || s.step == ScreeningStep.RESULT) {
            return null
        }
        return ScreeningDraftPayload(
            sessionUuid = s.sessionUuid,
            consentAtIso = s.consentAtIso,
            stepName = s.step.name,
            subject = s.subject,
            selectedCategories = s.selectedCategories.toList(),
            redFlagIndex = 0,
            symptomIndex = s.symptomIndex,
            durationDays = s.durationDays,
            isVulnerable = s.isVulnerableManual,
            hasAlarmSigns = s.hasAlarmSigns,
            hasDrugRiskFactor = s.hasDrugRiskFactor,
            answers = s.answers,
            startedAtEpochMs = startedAtEpochMs,
            vulnerableItems = s.selectedVulnerableItems.takeIf { it.isNotEmpty() },
            primaryCategory = s.primaryCategory,
            secondaryCategory = s.secondaryCategory,
            inSecondaryPathway = s.inSecondaryPathway,
            selectedTriggers = s.selectedTriggers.takeIf { it.isNotEmpty() },
            hasAllergyHistory = s.hasAllergyHistory,
            lastMealTime = s.lastMealTime.takeIf { it.isNotBlank() },
            painLocationName = s.painLocation?.name,
            primaryAnsweredSymptomCodes = s.primaryAnsweredSymptomCodes.takeIf { it.isNotEmpty() },
            skippedSymptomCodes = s.skippedSymptomCodes.takeIf { it.isNotEmpty() },
            allergyNote = s.allergyNote,
            selectedRiskItemIds = s.selectedRiskItemIds.takeIf { it.isNotEmpty() },
        )
    }

    companion object {
        const val KEY_ACTIVE_DRAFT_UUID = "active_draft_uuid"
    }
}
