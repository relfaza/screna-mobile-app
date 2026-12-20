package com.example.healio.ui.auth

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.OtpChallengeDto
import com.example.healio.data.remote.RegisterStartRequest
import com.example.healio.data.repository.AuthGateway
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthPage { LANDING, LOGIN, REGISTER, REGISTER_OTP, FORGOT }

@Immutable
data class RegisterFormState(
    val nama: String = "",
    val email: String = "",
    val noHp: String = "",
    val tanggalLahir: String? = null,
    val jenisKelamin: String? = null,
    val password: String = "",
    val konfirmasi: String = "",
    val agreed: Boolean = false,
)

@Immutable
data class AuthUiState(
    val page: AuthPage = AuthPage.LANDING,
    val loginIdentitas: String = "",
    val loginPassword: String = "",
    val loginNotice: String? = null,
    val staffBlockedMessage: String? = null,
    /** Wall-clock epoch ms (FUNC-07): bertahan lintas navigasi Landing ↔ Login & rotasi layar. */
    val lockedUntilEpochMs: Long = 0L,
    val registerForm: RegisterFormState = RegisterFormState(),
    val registerChallenge: OtpChallengeDto? = null,
    val registerOtpCode: String = "",
    val forgotIdentitas: String = "",
    val forgotChallenge: OtpChallengeDto? = null,
    val forgotOtpCode: String = "",
    val forgotNewPassword: String = "",
    val forgotConfirmPassword: String = "",
    val resendAvailableAtEpochMs: Long = 0L,
    val busy: Boolean = false,
    val info: String? = null,
    val error: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
)

sealed interface AuthEvent {
    data class OpenPage(val page: AuthPage) : AuthEvent
    data object Back : AuthEvent

    // Login
    data class LoginIdentitasChanged(val value: String) : AuthEvent
    data class LoginPasswordChanged(val value: String) : AuthEvent
    data object SubmitLogin : AuthEvent

    // Register
    data class UpdateRegisterForm(val transform: (RegisterFormState) -> RegisterFormState, val clearField: String? = null) : AuthEvent
    data object SubmitRegisterStart : AuthEvent
    data class RegisterOtpChanged(val value: String) : AuthEvent
    data object SubmitRegisterVerify : AuthEvent
    data object ResendRegisterOtp : AuthEvent

    // Forgot password
    data class ForgotIdentitasChanged(val value: String) : AuthEvent
    data object SubmitForgotSend : AuthEvent
    data class ForgotOtpChanged(val value: String) : AuthEvent
    data class ForgotNewPasswordChanged(val value: String) : AuthEvent
    data class ForgotConfirmPasswordChanged(val value: String) : AuthEvent
    data object SubmitForgotReset : AuthEvent
    data object ResendForgotOtp : AuthEvent
    data object ResetForgotChallenge : AuthEvent
}

/**
 * ViewModel S2 Autentikasi Pasien (ARCH-01, FUNC-07):
 * - Seluruh logika login, registrasi + OTP, lupa kata sandi, validasi, dan lockout 429 dipusatkan di sini.
 * - Request jaringan berjalan di [viewModelScope] (tidak batal saat rotasi layar).
 * - Timer lockout 429 bertahan lintas navigasi Landing ↔ Login.
 */
class AuthViewModel(
    private val gateway: AuthGateway,
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onEvent(event: AuthEvent) {
        when (event) {
            is AuthEvent.OpenPage -> _uiState.update {
                it.copy(
                    page = event.page,
                    error = null,
                    info = null,
                    fieldErrors = emptyMap(),
                    staffBlockedMessage = if (event.page == AuthPage.LOGIN) it.staffBlockedMessage else null,
                    loginNotice = if (event.page == AuthPage.FORGOT) null else it.loginNotice,
                )
            }

            AuthEvent.Back -> _uiState.update { s ->
                val target = when (s.page) {
                    AuthPage.REGISTER_OTP -> AuthPage.REGISTER
                    AuthPage.FORGOT -> AuthPage.LOGIN
                    else -> AuthPage.LANDING
                }
                s.copy(page = target, error = null, info = null, fieldErrors = emptyMap())
            }

            is AuthEvent.LoginIdentitasChanged ->
                _uiState.update { it.copy(loginIdentitas = event.value, error = null, staffBlockedMessage = null) }

            is AuthEvent.LoginPasswordChanged ->
                _uiState.update { it.copy(loginPassword = event.value, error = null, staffBlockedMessage = null) }

            AuthEvent.SubmitLogin -> submitLogin()

            is AuthEvent.UpdateRegisterForm -> _uiState.update { s ->
                s.copy(
                    registerForm = event.transform(s.registerForm),
                    fieldErrors = if (event.clearField != null) s.fieldErrors - event.clearField else s.fieldErrors,
                    error = null,
                )
            }

            AuthEvent.SubmitRegisterStart -> submitRegisterStart()

            is AuthEvent.RegisterOtpChanged -> {
                val clean = event.value.filter(Char::isDigit).take(6)
                _uiState.update { it.copy(registerOtpCode = clean, error = null) }
                if (clean.length == 6) submitRegisterVerify()
            }

            AuthEvent.SubmitRegisterVerify -> submitRegisterVerify()
            AuthEvent.ResendRegisterOtp -> resendOtp(isForgot = false)

            is AuthEvent.ForgotIdentitasChanged ->
                _uiState.update { it.copy(forgotIdentitas = event.value, error = null) }

            AuthEvent.SubmitForgotSend -> submitForgotSend()

            is AuthEvent.ForgotOtpChanged ->
                _uiState.update { it.copy(forgotOtpCode = event.value.filter(Char::isDigit).take(6), error = null) }

            is AuthEvent.ForgotNewPasswordChanged ->
                _uiState.update { it.copy(forgotNewPassword = event.value, fieldErrors = it.fieldErrors - "passwordBaru", error = null) }

            is AuthEvent.ForgotConfirmPasswordChanged ->
                _uiState.update { it.copy(forgotConfirmPassword = event.value, fieldErrors = it.fieldErrors - "konfirmasiPassword", error = null) }

            AuthEvent.SubmitForgotReset -> submitForgotReset()
            AuthEvent.ResendForgotOtp -> resendOtp(isForgot = true)

            AuthEvent.ResetForgotChallenge -> _uiState.update {
                it.copy(forgotChallenge = null, forgotOtpCode = "", error = null, info = null, fieldErrors = emptyMap())
            }
        }
    }

    private fun submitLogin() {
        val s = _uiState.value
        val now = clockEpochMs()
        if (s.busy || now < s.lockedUntilEpochMs || s.loginIdentitas.isBlank() || s.loginPassword.isEmpty()) return
        _uiState.update { it.copy(busy = true, error = null, staffBlockedMessage = null) }
        viewModelScope.launch {
            try {
                gateway.login(s.loginIdentitas, s.loginPassword)
                _uiState.update { it.copy(busy = false, loginPassword = "") }
            } catch (e: ApiException) {
                _uiState.update { cur ->
                    when (e.status) {
                        429 -> cur.copy(
                            busy = false,
                            lockedUntilEpochMs = clockEpochMs() + (e.retryAfterSeconds ?: 900) * 1000L,
                        )
                        403 -> cur.copy(busy = false, staffBlockedMessage = e.message)
                        else -> cur.copy(busy = false, error = e.message)
                    }
                }
            }
        }
    }

    private fun submitRegisterStart() {
        val s = _uiState.value
        if (s.busy) return
        val local = validateRegisterForm(s.registerForm)
        if (local.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = local, error = "Periksa kembali kolom yang ditandai.") }
            return
        }
        val f = s.registerForm
        _uiState.update { it.copy(busy = true, error = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            try {
                val sent = gateway.startRegistration(
                    RegisterStartRequest(
                        nama = f.nama.trim(),
                        email = f.email.trim(),
                        noHp = f.noHp.trim().ifEmpty { null },
                        tanggalLahir = f.tanggalLahir!!,
                        jenisKelamin = f.jenisKelamin!!,
                        password = f.password,
                        konfirmasiPassword = f.konfirmasi,
                        setujuKebijakanPrivasi = f.agreed,
                        disclaimerDisetujui = f.agreed,
                    )
                )
                _uiState.update {
                    it.copy(
                        busy = false,
                        registerChallenge = sent,
                        registerOtpCode = "",
                        resendAvailableAtEpochMs = clockEpochMs() + sent.kirimUlangDetik * 1000L,
                        page = AuthPage.REGISTER_OTP,
                    )
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(busy = false, fieldErrors = e.fields, error = e.message) }
            }
        }
    }

    private fun submitRegisterVerify() {
        val s = _uiState.value
        val c = s.registerChallenge ?: return
        if (s.busy || s.registerOtpCode.length != 6) return
        _uiState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                gateway.verifyRegistration(c.ref, s.registerOtpCode)
                _uiState.update { it.copy(busy = false) }
            } catch (e: ApiException) {
                _uiState.update { it.copy(busy = false, error = e.message, registerOtpCode = "") }
            }
        }
    }

    private fun submitForgotSend() {
        val s = _uiState.value
        if (s.busy || s.forgotIdentitas.isBlank()) return
        _uiState.update { it.copy(busy = true, error = null, info = null) }
        viewModelScope.launch {
            try {
                val sent = gateway.forgotPassword(s.forgotIdentitas)
                _uiState.update {
                    it.copy(
                        busy = false,
                        forgotChallenge = sent,
                        forgotOtpCode = "",
                        resendAvailableAtEpochMs = clockEpochMs() + sent.kirimUlangDetik * 1000L,
                    )
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(busy = false, error = e.message) }
            }
        }
    }

    private fun submitForgotReset() {
        val s = _uiState.value
        val c = s.forgotChallenge ?: return
        val local = buildMap {
            if (!isStrongPassword(s.forgotNewPassword)) put("passwordBaru", PASSWORD_RULE_TEXT)
            else if (s.forgotConfirmPassword != s.forgotNewPassword) {
                put("konfirmasiPassword", "Konfirmasi kata sandi tidak sama.")
            }
        }
        if (local.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = local) }
            return
        }
        if (s.busy || s.forgotOtpCode.length != 6) return
        _uiState.update { it.copy(busy = true, error = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            try {
                gateway.resetPassword(c.ref, s.forgotOtpCode, s.forgotNewPassword, s.forgotConfirmPassword)
                _uiState.update {
                    it.copy(
                        busy = false,
                        forgotChallenge = null,
                        forgotOtpCode = "",
                        forgotNewPassword = "",
                        forgotConfirmPassword = "",
                        loginNotice = "Kata sandi berhasil diperbarui dan semua sesi lama sudah dikeluarkan. Silakan masuk dengan kata sandi baru.",
                        page = AuthPage.LOGIN,
                    )
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(busy = false, fieldErrors = e.fields, error = e.message) }
            }
        }
    }

    private fun resendOtp(isForgot: Boolean) {
        val s = _uiState.value
        val now = clockEpochMs()
        if (s.busy || now < s.resendAvailableAtEpochMs) return
        val ref = (if (isForgot) s.forgotChallenge else s.registerChallenge)?.ref ?: return
        _uiState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val again = gateway.resendOtp(ref)
                _uiState.update { cur ->
                    val nextAvailable = clockEpochMs() + again.kirimUlangDetik * 1000L
                    if (isForgot) {
                        cur.copy(
                            busy = false,
                            forgotChallenge = again,
                            forgotOtpCode = "",
                            resendAvailableAtEpochMs = nextAvailable,
                            info = "Kode baru dikirim. Kode sebelumnya tidak berlaku lagi.",
                        )
                    } else {
                        cur.copy(
                            busy = false,
                            registerChallenge = again,
                            registerOtpCode = "",
                            resendAvailableAtEpochMs = nextAvailable,
                            info = "Kode baru dikirim ke ${again.dikirimKe}. Kode sebelumnya tidak berlaku lagi.",
                        )
                    }
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(busy = false, error = e.message) }
            }
        }
    }

    companion object {
        const val PASSWORD_RULE_TEXT = "Minimal 8 karakter, berisi huruf dan angka."

        fun isStrongPassword(pw: String): Boolean =
            pw.length >= 8 && pw.any(Char::isLetter) && pw.any(Char::isDigit)

        fun validateRegisterForm(f: RegisterFormState): Map<String, String> = buildMap {
            if (f.nama.trim().length !in 2..100) put("nama", "Nama wajib diisi (2–100 karakter).")
            if (!Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(f.email.trim())) put("email", "Format email tidak valid.")
            val digits = f.noHp.filter(Char::isDigit)
            if (f.noHp.isNotBlank() && digits.length !in 9..15) put("noHp", "Nomor HP tidak valid (9–15 digit).")
            if (f.tanggalLahir == null) put("tanggalLahir", "Pilih tanggal lahir.")
            if (f.jenisKelamin == null) put("jenisKelamin", "Pilih jenis kelamin.")
            if (!isStrongPassword(f.password)) put("password", PASSWORD_RULE_TEXT)
            else if (f.konfirmasi != f.password) put("konfirmasiPassword", "Konfirmasi kata sandi tidak sama.")
            if (!f.agreed) put("persetujuan", "Centang persetujuan kebijakan privasi dan disclaimer untuk melanjutkan.")
        }
    }
}
