package com.example.healio.data.repository

import com.example.healio.data.AuthRepository
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.OtpChallengeDto
import com.example.healio.data.remote.RegisterStartRequest

/**
 * Kontrak operasi autentikasi pasien untuk [com.example.healio.ui.auth.AuthViewModel] (ARCH-01, T12).
 */
interface AuthGateway {
    suspend fun login(identitas: String, password: String)
    suspend fun startRegistration(request: RegisterStartRequest): OtpChallengeDto
    suspend fun verifyRegistration(ref: String, kode: String)
    suspend fun resendOtp(ref: String): OtpChallengeDto
    suspend fun forgotPassword(identitas: String): OtpChallengeDto
    suspend fun resetPassword(ref: String, kode: String, passwordBaru: String, konfirmasi: String)
    suspend fun acceptDisclaimer()
}

class RemoteAuthGateway(private val auth: AuthRepository) : AuthGateway {
    override suspend fun login(identitas: String, password: String) = auth.login(identitas, password)
    override suspend fun startRegistration(request: RegisterStartRequest): OtpChallengeDto =
        auth.startRegistration(request)
    override suspend fun verifyRegistration(ref: String, kode: String) = auth.verifyRegistration(ref, kode)
    override suspend fun resendOtp(ref: String): OtpChallengeDto = auth.resendOtp(ref)
    override suspend fun forgotPassword(identitas: String): OtpChallengeDto = auth.forgotPassword(identitas)
    override suspend fun resetPassword(ref: String, kode: String, passwordBaru: String, konfirmasi: String) =
        auth.resetPassword(ref, kode, passwordBaru, konfirmasi)
    override suspend fun acceptDisclaimer() = auth.acceptDisclaimer()
}

/** Implementasi Fake in-memory untuk AuthViewModelTest (TC20, TC22, registrasi, lupa sandi). */
class FakeAuthGateway : AuthGateway {
    var nextLoginError: ApiException? = null
    var nextRegisterStartError: ApiException? = null
    var nextVerifyError: ApiException? = null
    var nextForgotError: ApiException? = null
    var nextResetError: ApiException? = null
    var loginCalls: Int = 0
        private set
    var registerStartCalls: Int = 0
        private set
    var verifyCalls: Int = 0
        private set
    var forgotCalls: Int = 0
        private set
    var resetCalls: Int = 0
        private set
    var resendCalls: Int = 0
        private set

    var nextChallenge = OtpChallengeDto(
        ref = "ref-001",
        dikirimKe = "d***@healio.id",
        kedaluwarsa = "2026-12-20T12:10:00Z",
        kirimUlangDetik = 60,
        kodeUji = "123456",
    )

    override suspend fun login(identitas: String, password: String) {
        loginCalls++
        nextLoginError?.let { throw it }
    }

    override suspend fun startRegistration(request: RegisterStartRequest): OtpChallengeDto {
        registerStartCalls++
        nextRegisterStartError?.let { throw it }
        return nextChallenge
    }

    override suspend fun verifyRegistration(ref: String, kode: String) {
        verifyCalls++
        nextVerifyError?.let { throw it }
    }

    override suspend fun resendOtp(ref: String): OtpChallengeDto {
        resendCalls++
        return nextChallenge.copy(ref = "$ref-r$resendCalls")
    }

    override suspend fun forgotPassword(identitas: String): OtpChallengeDto {
        forgotCalls++
        nextForgotError?.let { throw it }
        return nextChallenge
    }

    override suspend fun resetPassword(ref: String, kode: String, passwordBaru: String, konfirmasi: String) {
        resetCalls++
        nextResetError?.let { throw it }
    }

    override suspend fun acceptDisclaimer() = Unit
}
