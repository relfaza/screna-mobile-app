package com.example.screna.ui.history

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.screna.data.NetworkMonitor
import com.example.screna.data.remote.ApiException
import com.example.screna.data.remote.DoctorDto
import com.example.screna.data.remote.SessionDetailDto
import com.example.screna.data.remote.ShareInfoDto
import com.example.screna.data.remote.ShareOptionsDto
import com.example.screna.data.repository.HistoryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ShareWizardStep {
    CHECKING,
    OFFLINE_BLOCKED,
    STEP1_DOCTOR,
    STEP2_SCOPE_TTL,
    STEP3_CONSENT,
    SUCCESS,
}

@Immutable
data class ShareWizardUiState(
    val step: ShareWizardStep = ShareWizardStep.CHECKING,
    val statusMessage: String = "Memeriksa koneksi & sinkronisasi sesi…",
    val doctors: List<DoctorDto> = emptyList(),
    val filteredDoctors: List<DoctorDto> = emptyList(),
    val searchQuery: String = "",
    /** null = pakai kode akses SCR-... (fitur dilindungi K9). */
    val selectedDoctorId: Long? = null,
    val shareAnswers: Boolean = true,
    val shareRuleTrace: Boolean = true,
    val shareContext: Boolean = true,
    /** Masa berlaku TTL: 1, 3, atau 7 hari sesuai diagram & PRD F-8. */
    val ttlDays: Int = 3,
    val explicitConsent: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val createdShare: ShareInfoDto? = null,
    val cachedDetailForPdf: SessionDetailDto? = null,
) {
    val selectedDoctorName: String?
        get() = doctors.firstOrNull { it.id == selectedDoctorId }?.nama
}

sealed interface ShareWizardEvent {
    data object RetryCheck : ShareWizardEvent
    data class SearchQueryChanged(val query: String) : ShareWizardEvent
    data class SelectDoctor(val doctorId: Long?) : ShareWizardEvent
    data object NextFromStep1 : ShareWizardEvent
    data class ToggleAnswers(val checked: Boolean) : ShareWizardEvent
    data class ToggleRuleTrace(val checked: Boolean) : ShareWizardEvent
    data class ToggleContext(val checked: Boolean) : ShareWizardEvent
    data class SelectTtlDays(val days: Int) : ShareWizardEvent
    data object NextFromStep2 : ShareWizardEvent
    data class ToggleExplicitConsent(val checked: Boolean) : ShareWizardEvent
    data object SubmitShare : ShareWizardEvent
    data object Back : ShareWizardEvent
}

/**
 * ViewModel S8 - Wizard Berbagi ke Dokter 3 Langkah (UU PDP):
 * - Cek awal: Online & tersinkron? Bila offline -> tampilkan Info Offline + tawaran Fallback Unduh PDF.
 * - Langkah 1: Cari Dokter Terverifikasi (nama/spesialisasi/faskes) atau Kode Akses SCR-... (K9).
 * - Langkah 2: Data Minimization (cakupan data) & TTL (1 / 3 / 7 hari).
 * - Langkah 3: Konfirmasi Explicit Consent (UU PDP) -> terbitkan token 256-bit / kode SCR-....
 */
class ShareWizardViewModel(
    private val sessionId: Long,
    private val repository: HistoryRepository,
    private val networkMonitor: NetworkMonitor,
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShareWizardUiState())
    val uiState: StateFlow<ShareWizardUiState> = _uiState.asStateFlow()

    init {
        checkPreconditionsAndLoad()
    }

    fun onEvent(event: ShareWizardEvent) {
        when (event) {
            ShareWizardEvent.RetryCheck -> checkPreconditionsAndLoad()
            is ShareWizardEvent.SearchQueryChanged -> filterDoctors(event.query)
            is ShareWizardEvent.SelectDoctor -> _uiState.update { it.copy(selectedDoctorId = event.doctorId, error = null) }
            ShareWizardEvent.NextFromStep1 -> _uiState.update { it.copy(step = ShareWizardStep.STEP2_SCOPE_TTL, error = null) }
            is ShareWizardEvent.ToggleAnswers -> _uiState.update { it.copy(shareAnswers = event.checked) }
            is ShareWizardEvent.ToggleRuleTrace -> _uiState.update { it.copy(shareRuleTrace = event.checked) }
            is ShareWizardEvent.ToggleContext -> _uiState.update { it.copy(shareContext = event.checked) }
            is ShareWizardEvent.SelectTtlDays -> {
                if (event.days in setOf(1, 3, 7)) {
                    _uiState.update { it.copy(ttlDays = event.days) }
                }
            }
            ShareWizardEvent.NextFromStep2 -> _uiState.update {
                it.copy(step = ShareWizardStep.STEP3_CONSENT, explicitConsent = false, error = null)
            }
            is ShareWizardEvent.ToggleExplicitConsent -> _uiState.update { it.copy(explicitConsent = event.checked, error = null) }
            ShareWizardEvent.SubmitShare -> submitShare()
            ShareWizardEvent.Back -> handleBack()
        }
    }

    private fun checkPreconditionsAndLoad() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    step = ShareWizardStep.CHECKING,
                    statusMessage = "Memeriksa koneksi internet dan sinkronisasi sesi…",
                    error = null,
                )
            }
            if (!networkMonitor.isOnline()) {
                val cached = runCatching { repository.getCachedSessionDetail(sessionId) }.getOrNull()
                _uiState.update {
                    it.copy(
                        step = ShareWizardStep.OFFLINE_BLOCKED,
                        cachedDetailForPdf = cached,
                        error = "Berbagi ke ahli pakar membutuhkan koneksi internet. Anda tetap dapat mengunduh ringkasan PDF secara offline.",
                    )
                }
                return@launch
            }
            try {
                // Pastikan sesi tertunda di antrean sudah tersinkron sebelum berbagi.
                repository.syncPendingBeforeShare(isOnline = true)
                val doctors = repository.getVerifiedDoctors()
                val detail = runCatching { repository.getSessionDetail(sessionId) }.getOrNull()
                _uiState.update {
                    it.copy(
                        step = ShareWizardStep.STEP1_DOCTOR,
                        doctors = doctors,
                        filteredDoctors = doctors,
                        selectedDoctorId = doctors.firstOrNull()?.id,
                        cachedDetailForPdf = detail,
                        error = null,
                    )
                }
            } catch (e: ApiException) {
                val cached = runCatching { repository.getCachedSessionDetail(sessionId) }.getOrNull()
                if (e.isNetwork) {
                    _uiState.update {
                        it.copy(
                            step = ShareWizardStep.OFFLINE_BLOCKED,
                            cachedDetailForPdf = cached,
                            error = "Tidak dapat terhubung ke server Screna. Gunakan PDF offline atau coba lagi.",
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            step = ShareWizardStep.OFFLINE_BLOCKED,
                            cachedDetailForPdf = cached,
                            error = e.message ?: "Gagal memuat daftar dokter terverifikasi.",
                        )
                    }
                }
            }
        }
    }

    private fun filterDoctors(rawQuery: String) {
        val query = rawQuery.take(60)
        _uiState.update { it.copy(searchQuery = query) }
        val all = _uiState.value.doctors
        viewModelScope.launch {
            val filtered = withContext(computationDispatcher) {
                val q = query.trim().lowercase()
                if (q.isEmpty()) all
                else all.filter { d ->
                    d.nama.lowercase().contains(q) ||
                        d.spesialisasi?.lowercase()?.contains(q) == true ||
                        d.instansi?.lowercase()?.contains(q) == true
                }
            }
            _uiState.update { it.copy(filteredDoctors = filtered) }
        }
    }

    private fun submitShare() {
        val s = _uiState.value
        if (!s.explicitConsent || s.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            try {
                val created = repository.createShare(
                    sessionId = sessionId,
                    doctorId = s.selectedDoctorId,
                    options = ShareOptionsDto(
                        jawaban = s.shareAnswers,
                        jejakAturan = s.shareRuleTrace,
                        konteks = s.shareContext,
                    ),
                    days = s.ttlDays,
                )
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        createdShare = created,
                        step = ShareWizardStep.SUCCESS,
                    )
                }
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        error = e.message ?: "Gagal membagikan hasil skrining.",
                    )
                }
            }
        }
    }

    private fun handleBack() {
        _uiState.update { s ->
            when (s.step) {
                ShareWizardStep.STEP2_SCOPE_TTL -> s.copy(step = ShareWizardStep.STEP1_DOCTOR, error = null)
                ShareWizardStep.STEP3_CONSENT -> s.copy(step = ShareWizardStep.STEP2_SCOPE_TTL, error = null)
                else -> s
            }
        }
    }
}
