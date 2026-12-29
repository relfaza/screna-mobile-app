package com.example.healio.ui.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healio.data.NetworkMonitor
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.ProfileUpdateRequest
import com.example.healio.data.remote.ShareInfoDto
import com.example.healio.data.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class LogoutDialogMode { NONE, STANDARD_CONFIRM, PENDING_SYNC_WARNING }

@Immutable
data class ProfileUiState(
    val pendingSyncCount: Int = 0,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val activeShares: List<ShareInfoDto> = emptyList(),
    val loadingShares: Boolean = false,
    val logoutDialog: LogoutDialogMode = LogoutDialogMode.NONE,
    val passwordUpdated: Boolean = false,
)

sealed interface ProfileEvent {
    data object ClearFeedback : ProfileEvent
    data class SubmitEditProfile(
        val nama: String,
        val noHp: String,
        val tanggalLahir: String?,
        val jenisKelamin: String?,
        val kelompokRentanManual: Boolean,
        val riwayatAlergi: String = "",
    ) : ProfileEvent
    data class ToggleFollowUpReminder(val enabled: Boolean) : ProfileEvent
    data class SubmitChangePassword(
        val oldPassword: String,
        val newPassword: String,
        val confirmPassword: String,
    ) : ProfileEvent
    data object LoadActiveShares : ProfileEvent
    data class RevokeShare(val shareId: Long) : ProfileEvent
    data object RevokeAllShares : ProfileEvent
    data class SubmitDeleteAccount(val password: String, val confirmed: Boolean) : ProfileEvent
    data object RequestLogout : ProfileEvent
    data object DismissLogoutDialog : ProfileEvent
    data object SyncAndLogout : ProfileEvent
    data object ConfirmLogoutNow : ProfileEvent
}

/**
 * ViewModel Tab Profil, Pengaturan Aplikasi, Privasi Data (UU PDP), dan Logout (T14).
 */
class ProfileViewModel(
    private val repository: ProfileRepository,
    private val networkMonitor: NetworkMonitor,
    private val onCancelLocalReminders: () -> Unit = {},
    private val todayProvider: () -> LocalDate = LocalDate::now,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observePendingSyncCount().collect { count ->
                _uiState.update { it.copy(pendingSyncCount = count) }
            }
        }
    }

    fun onEvent(event: ProfileEvent) {
        when (event) {
            ProfileEvent.ClearFeedback -> _uiState.update {
                it.copy(message = null, error = null, fieldErrors = emptyMap(), passwordUpdated = false)
            }
            is ProfileEvent.SubmitEditProfile -> submitEditProfile(event)
            is ProfileEvent.ToggleFollowUpReminder -> toggleReminder(event.enabled)
            is ProfileEvent.SubmitChangePassword -> submitChangePassword(event)
            ProfileEvent.LoadActiveShares -> loadActiveShares()
            is ProfileEvent.RevokeShare -> revokeShare(event.shareId)
            ProfileEvent.RevokeAllShares -> revokeAllShares()
            is ProfileEvent.SubmitDeleteAccount -> submitDeleteAccount(event)
            ProfileEvent.RequestLogout -> {
                val mode = if (_uiState.value.pendingSyncCount > 0) {
                    LogoutDialogMode.PENDING_SYNC_WARNING
                } else {
                    LogoutDialogMode.STANDARD_CONFIRM
                }
                _uiState.update { it.copy(logoutDialog = mode, error = null) }
            }
            ProfileEvent.DismissLogoutDialog -> _uiState.update { it.copy(logoutDialog = LogoutDialogMode.NONE) }
            ProfileEvent.SyncAndLogout -> syncAndLogout()
            ProfileEvent.ConfirmLogoutNow -> performLogout()
        }
    }

    private fun submitEditProfile(event: ProfileEvent.SubmitEditProfile) {
        val errors = validateProfile(
            nama = event.nama,
            noHp = event.noHp,
            tanggalLahir = event.tanggalLahir,
            jenisKelamin = event.jenisKelamin,
            today = todayProvider(),
        )
        if (errors.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    fieldErrors = errors,
                    error = "Periksa kembali kolom profil yang ditandai.",
                    message = null,
                )
            }
            return
        }
        val birthYear = event.tanggalLahir?.let { runCatching { LocalDate.parse(it).year }.getOrNull() }
        _uiState.update { it.copy(busy = true, error = null, message = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            try {
                repository.updateProfile(
                    ProfileUpdateRequest(
                        nama = event.nama.trim(),
                        noHp = event.noHp.trim().ifEmpty { null },
                        tanggalLahir = event.tanggalLahir,
                        jenisKelamin = event.jenisKelamin,
                        tahunLahir = birthYear,
                        kelompokRentanManual = event.kelompokRentanManual,
                        riwayatAlergi = event.riwayatAlergi.trim().take(250),
                    )
                )
                _uiState.update {
                    it.copy(
                        busy = false,
                        message = "Profil berhasil diperbarui. Aturan kelompok rentan (F02), G22, dan riwayat alergi (E11) otomatis menyesuaikan.",
                    )
                }
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        busy = false,
                        fieldErrors = e.fields,
                        error = e.message ?: "Gagal memperbarui profil.",
                    )
                }
            }
        }
    }

    private fun toggleReminder(enabled: Boolean) {
        if (!enabled) onCancelLocalReminders()
        _uiState.update { it.copy(busy = true, error = null, message = null) }
        viewModelScope.launch {
            try {
                repository.updateProfile(ProfileUpdateRequest(pengingatAktif = enabled))
                _uiState.update {
                    it.copy(
                        busy = false,
                        message = if (enabled) "Pengingat cek ulang (Konsultasi Dokter & Rawat Mandiri) diaktifkan." else "Pengingat cek ulang dimatikan.",
                    )
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(busy = false, error = e.message ?: "Gagal menyimpan pengaturan notifikasi.") }
            }
        }
    }

    private fun submitChangePassword(event: ProfileEvent.SubmitChangePassword) {
        val errors = validatePasswordChange(event.oldPassword, event.newPassword, event.confirmPassword)
        if (errors.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    fieldErrors = errors,
                    error = "Periksa kembali isian kata sandi Anda.",
                    message = null,
                    passwordUpdated = false,
                )
            }
            return
        }
        _uiState.update { it.copy(busy = true, error = null, message = null, fieldErrors = emptyMap(), passwordUpdated = false) }
        viewModelScope.launch {
            try {
                repository.changePassword(event.oldPassword, event.newPassword, event.confirmPassword)
                _uiState.update {
                    it.copy(
                        busy = false,
                        passwordUpdated = true,
                        message = "Kata sandi berhasil diperbarui. Semua sesi di perangkat lain telah dicabut.",
                    )
                }
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        busy = false,
                        fieldErrors = e.fields,
                        error = e.message ?: "Gagal mengubah kata sandi.",
                    )
                }
            }
        }
    }

    private fun loadActiveShares() {
        _uiState.update { it.copy(loadingShares = true, error = null) }
        viewModelScope.launch {
            try {
                val shares = repository.getActiveShares()
                _uiState.update { it.copy(loadingShares = false, activeShares = shares) }
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        loadingShares = false,
                        error = e.message ?: "Daftar izin berbagi aktif tidak dapat dimuat.",
                    )
                }
            }
        }
    }

    private fun revokeShare(shareId: Long) {
        _uiState.update { it.copy(busy = true, error = null, message = null) }
        viewModelScope.launch {
            try {
                repository.revokeShare(shareId)
                val remaining = _uiState.value.activeShares.filterNot { it.id == shareId }
                _uiState.update {
                    it.copy(
                        busy = false,
                        activeShares = remaining,
                        message = "Izin berbagi berhasil dicabut seketika.",
                    )
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(busy = false, error = e.message ?: "Gagal mencabut izin berbagi.") }
            }
        }
    }

    private fun revokeAllShares() {
        _uiState.update { it.copy(busy = true, error = null, message = null) }
        viewModelScope.launch {
            try {
                val count = repository.revokeAllShares()
                _uiState.update {
                    it.copy(
                        busy = false,
                        activeShares = emptyList(),
                        message = if (count > 0) "$count izin berbagi aktif berhasil dicabut sekaligus."
                        else "Tidak ada izin berbagi aktif.",
                    )
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(busy = false, error = e.message ?: "Gagal mencabut semua izin berbagi.") }
            }
        }
    }

    private fun submitDeleteAccount(event: ProfileEvent.SubmitDeleteAccount) {
        val errors = buildMap {
            if (event.password.isBlank()) put("password", "Masukkan kata sandi Anda untuk konfirmasi.")
            if (!event.confirmed) put("confirm", "Centang konfirmasi penghapusan akun permanen.")
        }
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors, error = "Lengkapi konfirmasi penghapusan akun.") }
            return
        }
        _uiState.update { it.copy(busy = true, error = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            try {
                repository.deleteAccount(event.password)
                _uiState.update { it.copy(busy = false) }
            } catch (e: ApiException) {
                _uiState.update { it.copy(busy = false, error = e.message ?: "Gagal menghapus akun.") }
            }
        }
    }

    private fun syncAndLogout() {
        _uiState.update { it.copy(busy = true, logoutDialog = LogoutDialogMode.NONE, error = null) }
        viewModelScope.launch {
            repository.syncPendingBeforeLogout(isOnline = networkMonitor.isOnline())
            repository.logout()
            _uiState.update { it.copy(busy = false) }
        }
    }

    private fun performLogout() {
        _uiState.update { it.copy(busy = true, logoutDialog = LogoutDialogMode.NONE, error = null) }
        viewModelScope.launch {
            repository.logout()
            _uiState.update { it.copy(busy = false) }
        }
    }

    companion object {
        fun validateProfile(
            nama: String,
            noHp: String,
            tanggalLahir: String?,
            jenisKelamin: String?,
            today: LocalDate,
        ): Map<String, String> = buildMap {
            if (nama.trim().length !in 2..100) put("nama", "Nama lengkap wajib diisi (2-100 karakter).")
            val digits = noHp.filter(Char::isDigit)
            if (noHp.isNotBlank() && digits.length !in 9..15) put("noHp", "Nomor HP tidak valid (9-15 digit).")
            if (tanggalLahir != null) {
                val parsed = runCatching { LocalDate.parse(tanggalLahir) }.getOrNull()
                if (parsed == null || parsed.year < 1900 || parsed.isAfter(today)) {
                    put("tanggalLahir", "Tanggal lahir tidak valid atau berada di masa depan.")
                }
            }
            if (jenisKelamin != null && jenisKelamin !in setOf("L", "P")) {
                put("jenisKelamin", "Pilih jenis kelamin yang valid.")
            }
        }

        fun validatePasswordChange(
            oldPassword: String,
            newPassword: String,
            confirmPassword: String,
        ): Map<String, String> = buildMap {
            if (oldPassword.isEmpty()) put("passwordLama", "Kata sandi lama wajib diisi.")
            val strong = newPassword.length >= 8 && newPassword.any(Char::isLetter) && newPassword.any(Char::isDigit)
            if (!strong) {
                put("passwordBaru", "Kata sandi baru minimal 8 karakter, berisi huruf dan angka.")
            } else if (newPassword == oldPassword) {
                put("passwordBaru", "Kata sandi baru tidak boleh sama dengan kata sandi lama.")
            }
            if (confirmPassword != newPassword) {
                put("konfirmasiPassword", "Konfirmasi kata sandi baru tidak sama.")
            }
        }
    }
}
