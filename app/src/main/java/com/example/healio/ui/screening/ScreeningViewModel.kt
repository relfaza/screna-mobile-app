package com.example.healio.ui.screening

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healio.AppContainer
import com.example.healio.data.remote.ApiException
import com.example.healio.domain.isVulnerableByAge
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.domain.model.ScreeningInput
import com.example.healio.domain.model.ScreeningResult
import com.example.healio.domain.model.SymptomInfo
import com.example.healio.domain.redFlagQuestions
import com.example.healio.domain.symptomQuestionsFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Step { CATEGORY, RED_FLAG, CONTEXT, SYMPTOMS, RESULT }

data class ScreeningUiState(
    val kb: KnowledgeBase? = null,
    val step: Step = Step.CATEGORY,
    val category: String? = null,
    val answers: Map<String, Boolean> = emptyMap(),
    val redFlagIndex: Int = 0,
    val symptomIndex: Int = 0,
    val durationDays: Int? = null,
    val isVulnerable: Boolean = false,
    val hasAlarmSigns: Boolean = false,
    val result: ScreeningResult? = null,
    val savedId: Long? = null,
    val saving: Boolean = false,
    val error: String? = null,
    /** Penjelasan bila hasil yang tersimpan di server berbeda dari hasil perangkat (versi KB berbeda). */
    val savedNotice: String? = null,
) {
    val redFlags: List<SymptomInfo> get() = kb?.let(::redFlagQuestions).orEmpty()
    val symptoms: List<SymptomInfo> get() = if (kb != null && category != null) symptomQuestionsFor(kb, category) else emptyList()
    val progress: Float
        get() {
            val total = redFlags.size + 1 + symptoms.size
            val done = when (step) {
                Step.CATEGORY -> 0
                Step.RED_FLAG -> redFlagIndex
                Step.CONTEXT -> redFlags.size
                Step.SYMPTOMS -> redFlags.size + 1 + symptomIndex
                Step.RESULT -> total
            }
            return if (total == 0) 0f else done.toFloat() / total
        }
}

/** Mesin keadaan alur skrining: keluhan → red flag → konteks → gejala → hasil (offline). */
class ScreeningViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(ScreeningUiState())
    val state: StateFlow<ScreeningUiState> = _state.asStateFlow()
    private var startedAt = 0L
    private var durationSeconds = 0

    init {
        viewModelScope.launch {
            val kb = container.knowledgeBase.current()
            val user = container.auth.current()?.user
            val vulnerable = user != null && (user.kelompokRentanManual || isVulnerableByAge(user.tahunLahir))
            _state.update { it.copy(kb = kb, isVulnerable = vulnerable) }
        }
    }

    fun chooseCategory(code: String) {
        startedAt = System.currentTimeMillis()
        _state.update {
            it.copy(category = code, answers = emptyMap(), redFlagIndex = 0, symptomIndex = 0, step = Step.RED_FLAG,
                result = null, savedId = null, error = null, savedNotice = null)
        }
    }

    fun answerRedFlag(value: Boolean) {
        val s = _state.value
        val q = s.redFlags.getOrNull(s.redFlagIndex) ?: return
        val answers = s.answers + (q.code to value)
        when {
            // Jalur darurat: tanda bahaya langsung dinilai tanpa pertanyaan lanjutan.
            value -> { _state.update { it.copy(answers = answers) }; evaluate() }
            s.redFlagIndex + 1 < s.redFlags.size -> _state.update { it.copy(answers = answers, redFlagIndex = s.redFlagIndex + 1) }
            else -> _state.update { it.copy(answers = answers, step = Step.CONTEXT) }
        }
    }

    fun setDuration(days: Int?) = _state.update { it.copy(durationDays = days?.coerceIn(0, 365)) }
    fun setVulnerable(v: Boolean) = _state.update { it.copy(isVulnerable = v) }
    fun setAlarmSigns(v: Boolean) = _state.update { it.copy(hasAlarmSigns = v) }

    fun confirmContext() {
        if (_state.value.durationDays == null) return
        _state.update { it.copy(step = Step.SYMPTOMS, symptomIndex = 0) }
        if (_state.value.symptoms.isEmpty()) evaluate()
    }

    fun answerSymptom(value: Boolean) {
        val s = _state.value
        val q = s.symptoms.getOrNull(s.symptomIndex) ?: return
        val answers = s.answers + (q.code to value)
        if (s.symptomIndex + 1 < s.symptoms.size) {
            _state.update { it.copy(answers = answers, symptomIndex = s.symptomIndex + 1) }
        } else {
            _state.update { it.copy(answers = answers) }
            evaluate()
        }
    }

    fun back() = _state.update { s ->
        when (s.step) {
            Step.RED_FLAG -> if (s.redFlagIndex > 0) s.copy(redFlagIndex = s.redFlagIndex - 1) else s.copy(step = Step.CATEGORY)
            Step.CONTEXT -> s.copy(step = Step.RED_FLAG, redFlagIndex = (s.redFlags.size - 1).coerceAtLeast(0))
            Step.SYMPTOMS -> if (s.symptomIndex > 0) s.copy(symptomIndex = s.symptomIndex - 1) else s.copy(step = Step.CONTEXT)
            else -> s
        }
    }

    private fun evaluate() {
        durationSeconds = ((System.currentTimeMillis() - startedAt) / 1000).toInt().coerceAtLeast(1)
        viewModelScope.launch {
            val s = _state.value
            val result = container.knowledgeBase.engine().infer(
                ScreeningInput(s.answers, s.durationDays ?: 0, s.isVulnerable, s.hasAlarmSigns)
            )
            _state.update { it.copy(result = result, step = Step.RESULT) }
        }
    }

    fun save() {
        val s = _state.value
        val result = s.result ?: return
        val category = s.category ?: return
        if (s.saving || s.savedId != null) return
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                val saved = container.screenings.save(
                    category = category,
                    answers = s.answers,
                    durationDays = s.durationDays ?: 0,
                    isVulnerable = s.isVulnerable,
                    hasAlarmSigns = s.hasAlarmSigns,
                    durationSeconds = durationSeconds,
                )
                val server = saved.result
                // Server menilai ulang dengan basis pengetahuan terbit; bila berbeda, hasil server yang berlaku.
                val changed = server.triageCode != result.triageCode ||
                    server.primarySuspected?.code != result.primarySuspected?.code
                val notice = when {
                    changed -> "Basis pengetahuan di server lebih baru (v${server.kbVersion}) dan memberi hasil yang berbeda. " +
                        "Hasil di atas sudah diperbarui sesuai versi server — ikuti hasil ini."
                    server.kbVersion != result.kbVersion -> "Tersimpan dengan basis pengetahuan server v${server.kbVersion}; hasilnya sama."
                    else -> null
                }
                _state.update { it.copy(savedId = saved.id, saving = false, result = server, savedNotice = notice) }
                if (server.kbVersion > result.kbVersion) {
                    container.syncKnowledgeBase()
                    _state.update { it.copy(kb = container.knowledgeBase.current()) }
                }
            } catch (e: ApiException) {
                _state.update { it.copy(saving = false, error = e.message) }
            }
        }
    }

    fun restart() {
        _state.update { ScreeningUiState(kb = it.kb, isVulnerable = it.isVulnerable) }
        // Pakai basis pengetahuan terbaru bila tersinkron di latar belakang.
        viewModelScope.launch {
            val kb = container.knowledgeBase.current()
            _state.update { it.copy(kb = kb) }
        }
    }
}
