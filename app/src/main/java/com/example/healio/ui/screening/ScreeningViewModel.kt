package com.example.healio.ui.screening

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healio.data.repository.ScreeningDraftPayload
import com.example.healio.data.repository.ScreeningSessionStore
import com.example.healio.domain.engine.AnswerOption
import com.example.healio.domain.engine.AnswerType
import com.example.healio.domain.engine.AnswerTypeCatalog
import com.example.healio.domain.engine.ClinicalSupplement
import com.example.healio.domain.engine.HybridScreeningEvaluator
import com.example.healio.domain.engine.HybridScreeningInput
import com.example.healio.domain.engine.HybridScreeningResult
import com.example.healio.domain.engine.ScreeningSubject
import com.example.healio.domain.engine.SymptomAnswer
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

enum class ScreeningStep { SUBJECT, RED_FLAG, CONTEXT, COMPLAINT, SYMPTOMS, RESULT }

@Immutable
data class ScreeningUiState(
    val sessionUuid: String = UUID.randomUUID().toString(),
    val consentAtIso: String = Instant.now().toString(),
    val kb: KnowledgeBase? = null,
    val step: ScreeningStep = ScreeningStep.SUBJECT,
    val subject: ScreeningSubject = ScreeningSubject(),
    val selfProfileSubject: ScreeningSubject = ScreeningSubject(),
    val selectedCategories: Set<String> = emptySet(),
    val answers: Map<String, SymptomAnswer> = emptyMap(),
    val redFlagIndex: Int = 0,
    val symptomIndex: Int = 0,
    val durationDays: Int? = null,
    val isVulnerableManual: Boolean = false,
    val hasAlarmSigns: Boolean = false,
    val hasDrugRiskFactor: Boolean = false,
    val showCancelDialog: Boolean = false,
    val isCommitting: Boolean = false,
    val result: HybridScreeningResult? = null,
    val savedServerId: Long? = null,
    val syncedOnline: Boolean = false,
    val syncNotice: String? = null,
) {
    val redFlags: List<SymptomInfo>
        get() = kb?.let { ClinicalSupplement.redFlagSymptomsFor(it, subject) }.orEmpty()

    val symptoms: List<SymptomInfo>
        get() {
            val loadedKb = kb ?: return emptyList()
            if (selectedCategories.isEmpty()) return emptyList()
            val hasAbdominalCramp = answers["G10"]?.asBoolean == true
            return ClinicalSupplement.adaptiveSymptomsFor(
                kb = loadedKb,
                selectedCategories = selectedCategories,
                includeAppendicitisSigns = hasAbdominalCramp,
            )
        }

    val currentRedFlag: SymptomInfo? get() = redFlags.getOrNull(redFlagIndex)
    val currentSymptom: SymptomInfo? get() = symptoms.getOrNull(symptomIndex)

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

    /** 3 tahap progress bar sesuai PRD F-4: 1 Tanda Bahaya, 2 Informasi Umum, 3 Gejala. */
    val stageNumber: Int
        get() = when (step) {
            ScreeningStep.SUBJECT, ScreeningStep.RED_FLAG -> 1
            ScreeningStep.CONTEXT, ScreeningStep.COMPLAINT -> 2
            ScreeningStep.SYMPTOMS, ScreeningStep.RESULT -> 3
        }

    val progress: Float
        get() {
            val rfCount = redFlags.size.coerceAtLeast(1)
            val symCount = symptoms.size.coerceAtLeast(4)
            val total = 1 + rfCount + 2 + symCount
            val done = when (step) {
                ScreeningStep.SUBJECT -> 0
                ScreeningStep.RED_FLAG -> 1 + redFlagIndex
                ScreeningStep.CONTEXT -> 1 + rfCount
                ScreeningStep.COMPLAINT -> 1 + rfCount + 1
                ScreeningStep.SYMPTOMS -> 1 + rfCount + 2 + symptomIndex
                ScreeningStep.RESULT -> total
            }
            return (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }

    companion object {
        private val RED_FLAG_CODES_ALL = setOf("G17", "G18", "G19", "G20", "G21", "G22")
    }
}

sealed interface ScreeningEvent {
    data object SelectSelfSubject : ScreeningEvent
    data class SelectFamilySubject(val ageYears: Int, val gender: String) : ScreeningEvent
    data class AnswerRedFlag(val yes: Boolean) : ScreeningEvent
    data object SkipRemainingAfterRedFlag : ScreeningEvent
    data class SetDuration(val days: Int?) : ScreeningEvent
    data class SetVulnerableManual(val value: Boolean) : ScreeningEvent
    data class SetAlarmSigns(val value: Boolean) : ScreeningEvent
    data class SetDrugRiskFactor(val value: Boolean) : ScreeningEvent
    data object ConfirmContext : ScreeningEvent
    data class ToggleComplaint(val code: String) : ScreeningEvent
    data object ConfirmComplaints : ScreeningEvent
    data class AnswerSymptom(val option: AnswerOption) : ScreeningEvent
    data object Back : ScreeningEvent
    data object RequestCancel : ScreeningEvent
    data object DismissCancelDialog : ScreeningEvent
    data object SaveDraftAndExit : ScreeningEvent
    data object DiscardDraftAndExit : ScreeningEvent
    data object Restart : ScreeningEvent
}

sealed interface ScreeningEffect {
    data object ExitToHome : ScreeningEffect
}

/**
 * ViewModel Core Screening (S4 → Engine Hybrid+CF → Atomic Room Persistence + Background Sync → S5/S6).
 *
 * Kepatuhan klinis:
 * - K4: Red flag & triase deterministik; CF hanya untuk peringkat dugaan.
 * - K5: Tipe jawaban adaptif (Ya/Tidak, frekuensi, intensitas 3 tingkat, suhu, Bristol 1–7).
 * - K6: Red flag TIDAK menghentikan pertanyaan; banner 119 + tombol "Lewati sisa pertanyaan" muncul di setiap layar.
 * - K7: Hasil S5 & S6 menyertakan dugaan + skor CF dan daftar "Jawaban Anda".
 */
class ScreeningViewModel(
    private val loadKnowledgeBase: suspend () -> KnowledgeBase,
    private val loadSelfProfile: suspend () -> Pair<ScreeningSubject, Boolean>,
    private val sessionStore: ScreeningSessionStore,
    private val resumeDraftId: String? = null,
    private val onSyncKnowledgeBase: (suspend () -> Unit)? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScreeningUiState())
    val uiState: StateFlow<ScreeningUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<ScreeningEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<ScreeningEffect> = _effects.asSharedFlow()

    private var startedAtEpochMs: Long = System.currentTimeMillis()
    private var evaluator: HybridScreeningEvaluator? = null

    init {
        viewModelScope.launch {
            val kb = loadKnowledgeBase()
            evaluator = HybridScreeningEvaluator(kb)
            val (selfSubject, defaultVulnerable) = runCatching { loadSelfProfile() }
                .getOrElse { ScreeningSubject() to false }

            val restored = resumeDraftId?.let { sessionStore.loadDraft(it) }
            if (restored != null) {
                startedAtEpochMs = restored.startedAtEpochMs
                val step = runCatching { ScreeningStep.valueOf(restored.stepName) }
                    .getOrDefault(ScreeningStep.RED_FLAG)
                _uiState.update {
                    it.copy(
                        sessionUuid = restored.sessionUuid,
                        consentAtIso = restored.consentAtIso,
                        kb = kb,
                        step = if (step == ScreeningStep.RESULT) ScreeningStep.SYMPTOMS else step,
                        subject = restored.subject,
                        selfProfileSubject = selfSubject,
                        selectedCategories = restored.selectedCategories.toSet(),
                        answers = restored.answers,
                        redFlagIndex = restored.redFlagIndex.coerceAtLeast(0),
                        symptomIndex = restored.symptomIndex.coerceAtLeast(0),
                        durationDays = restored.durationDays,
                        isVulnerableManual = restored.isVulnerable,
                        hasAlarmSigns = restored.hasAlarmSigns,
                        hasDrugRiskFactor = restored.hasDrugRiskFactor,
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
                    it.copy(
                        subject = self,
                        step = ScreeningStep.RED_FLAG,
                        redFlagIndex = 0,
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
                _uiState.update { it.copy(isVulnerableManual = event.value) }

            is ScreeningEvent.SetAlarmSigns ->
                _uiState.update { it.copy(hasAlarmSigns = event.value) }

            is ScreeningEvent.SetDrugRiskFactor ->
                _uiState.update { it.copy(hasDrugRiskFactor = event.value) }

            ScreeningEvent.ConfirmContext -> {
                if (_uiState.value.durationDays == null) return
                _uiState.update { it.copy(step = ScreeningStep.COMPLAINT) }
                autoSaveDraft()
            }

            is ScreeningEvent.ToggleComplaint -> {
                _uiState.update { s ->
                    val next = if (event.code in s.selectedCategories) {
                        s.selectedCategories - event.code
                    } else {
                        s.selectedCategories + event.code
                    }
                    s.copy(selectedCategories = next)
                }
            }

            ScreeningEvent.ConfirmComplaints -> {
                val s = _uiState.value
                if (s.selectedCategories.isEmpty()) return
                _uiState.update { it.copy(step = ScreeningStep.SYMPTOMS, symptomIndex = 0) }
                if (_uiState.value.symptoms.isEmpty()) {
                    evaluateAndCommit()
                } else {
                    autoSaveDraft()
                }
            }

            is ScreeningEvent.AnswerSymptom -> handleSymptomAnswer(event.option)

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
                    _uiState.update { it.copy(showCancelDialog = false) }
                    _effects.tryEmit(ScreeningEffect.ExitToHome)
                }
            }

            ScreeningEvent.Restart -> {
                startedAtEpochMs = System.currentTimeMillis()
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
        val updatedState = s.copy(answers = updatedAnswers)
        val nextSymptoms = updatedState.symptoms
        if (s.symptomIndex + 1 < nextSymptoms.size) {
            _uiState.update { it.copy(answers = updatedAnswers, symptomIndex = s.symptomIndex + 1) }
            autoSaveDraft()
        } else {
            _uiState.update { it.copy(answers = updatedAnswers) }
            evaluateAndCommit()
        }
    }

    /**
     * Sesuai diagram: Kembali ke soal sebelumnya menghapus fakta soal sebelumnya di Working Memory
     * dan memperbarui draf lokal di Room.
     */
    private fun handleBack() {
        val s = _uiState.value
        when (s.step) {
            ScreeningStep.SUBJECT -> _effects.tryEmit(ScreeningEffect.ExitToHome)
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
                    _uiState.update { it.copy(step = ScreeningStep.SUBJECT) }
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
            ScreeningStep.COMPLAINT -> {
                _uiState.update { it.copy(step = ScreeningStep.CONTEXT) }
                autoSaveDraft()
            }
            ScreeningStep.SYMPTOMS -> {
                if (s.symptomIndex > 0) {
                    val prevIdx = s.symptomIndex - 1
                    val prevCode = s.symptoms.getOrNull(prevIdx)?.code
                    _uiState.update {
                        it.copy(
                            symptomIndex = prevIdx,
                            answers = if (prevCode != null) it.answers - prevCode else it.answers,
                        )
                    }
                    autoSaveDraft()
                } else {
                    _uiState.update { it.copy(step = ScreeningStep.COMPLAINT) }
                    autoSaveDraft()
                }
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
        )
        val result = eval.evaluate(input)
        _uiState.update {
            it.copy(
                result = result,
                step = ScreeningStep.RESULT,
                isCommitting = true,
            )
        }

        // Transaksi atomik Room (< 20 ms) + jadwal FollowUpReminderWorker + Background Sync non-blocking.
        viewModelScope.launch {
            val primaryCategory = s.selectedCategories.firstOrNull() ?: "ABDOMINAL_PAIN"
            val outcome = runCatching {
                sessionStore.commitFinalSession(
                    sessionUuid = s.sessionUuid,
                    consentAtIso = s.consentAtIso,
                    primaryCategory = primaryCategory,
                    answersBoolean = input.toBooleanAnswers(),
                    durationDays = input.durationDays,
                    isVulnerable = s.effectiveVulnerable,
                    hasAlarmSigns = s.hasAlarmSigns,
                    durationSeconds = durationSeconds,
                    result = result,
                )
            }.getOrNull()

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
    }

    private fun autoSaveDraft() {
        val payload = buildDraftPayload(_uiState.value) ?: return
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
        )
    }
}
