package com.example.healio

import com.example.healio.data.STAFF_ACCOUNT_MESSAGE
import com.example.healio.data.remote.ApiException
import com.example.healio.data.repository.FakeAuthGateway
import com.example.healio.ui.auth.AuthEvent
import com.example.healio.ui.auth.AuthPage
import com.example.healio.ui.auth.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private var nowMs: Long = 1_766_200_000_000L

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loginSuccessClearsPasswordAndCallsGateway() = runTest(testDispatcher) {
        val gateway = FakeAuthGateway()
        val vm = AuthViewModel(gateway) { nowMs }

        vm.onEvent(AuthEvent.OpenPage(AuthPage.LOGIN))
        vm.onEvent(AuthEvent.LoginIdentitasChanged("dina@healio.id"))
        vm.onEvent(AuthEvent.LoginPasswordChanged("Healio123!"))
        vm.onEvent(AuthEvent.SubmitLogin)
        advanceUntilIdle()

        assertEquals(1, gateway.loginCalls)
        assertEquals("", vm.uiState.value.loginPassword)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun tc20StaffAccount403ShowsStaffBlockedMessage() = runTest(testDispatcher) {
        val gateway = FakeAuthGateway().apply {
            nextLoginError = ApiException(403, STAFF_ACCOUNT_MESSAGE)
        }
        val vm = AuthViewModel(gateway) { nowMs }

        vm.onEvent(AuthEvent.OpenPage(AuthPage.LOGIN))
        vm.onEvent(AuthEvent.LoginIdentitasChanged("dokter@healio.id"))
        vm.onEvent(AuthEvent.LoginPasswordChanged("Healio123!"))
        vm.onEvent(AuthEvent.SubmitLogin)
        advanceUntilIdle()

        assertEquals(STAFF_ACCOUNT_MESSAGE, vm.uiState.value.staffBlockedMessage)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun tc22Lockout429PersistsAcrossBackToLandingAndBlocksRetry() = runTest(testDispatcher) {
        val gateway = FakeAuthGateway().apply {
            nextLoginError = ApiException(429, "Terlalu banyak percobaan", retryAfterSeconds = 60)
        }
        val vm = AuthViewModel(gateway) { nowMs }

        vm.onEvent(AuthEvent.OpenPage(AuthPage.LOGIN))
        vm.onEvent(AuthEvent.LoginIdentitasChanged("dina@healio.id"))
        vm.onEvent(AuthEvent.LoginPasswordChanged("Salah123!"))
        vm.onEvent(AuthEvent.SubmitLogin)
        advanceUntilIdle()

        assertEquals(nowMs + 60_000L, vm.uiState.value.lockedUntilEpochMs)
        assertEquals(1, gateway.loginCalls)

        // Kembali ke Landing lalu masuk lagi ke Login: lockout TIDAK reset (FUNC-07)
        vm.onEvent(AuthEvent.Back)
        assertEquals(AuthPage.LANDING, vm.uiState.value.page)
        vm.onEvent(AuthEvent.OpenPage(AuthPage.LOGIN))
        assertEquals(nowMs + 60_000L, vm.uiState.value.lockedUntilEpochMs)

        // Percobaan ulang sebelum lockout habis harus diblokir di sisi ViewModel
        vm.onEvent(AuthEvent.SubmitLogin)
        advanceUntilIdle()
        assertEquals(1, gateway.loginCalls)

        // Setelah melewati waktu lockout, percobaan diizinkan kembali
        nowMs += 61_000L
        gateway.nextLoginError = null
        vm.onEvent(AuthEvent.SubmitLogin)
        advanceUntilIdle()
        assertEquals(2, gateway.loginCalls)
    }

    @Test
    fun registerValidationAndOtpAutoVerifyFlow() = runTest(testDispatcher) {
        val gateway = FakeAuthGateway()
        val vm = AuthViewModel(gateway) { nowMs }

        vm.onEvent(AuthEvent.OpenPage(AuthPage.REGISTER))
        // Submit form kosong -> muncul error per field tanpa memanggil server
        vm.onEvent(AuthEvent.SubmitRegisterStart)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.fieldErrors.containsKey("nama"))
        assertTrue(vm.uiState.value.fieldErrors.containsKey("email"))
        assertTrue(vm.uiState.value.fieldErrors.containsKey("password"))
        assertEquals(0, gateway.registerStartCalls)

        // Isi form valid
        vm.onEvent(
            AuthEvent.UpdateRegisterForm(
                transform = {
                    it.copy(
                        nama = "Budi Santoso",
                        email = "budi@example.com",
                        noHp = "081234567890",
                        tanggalLahir = "1998-05-12",
                        jenisKelamin = "L",
                        password = "Password123",
                        konfirmasi = "Password123",
                        agreed = true,
                    )
                }
            )
        )
        vm.onEvent(AuthEvent.SubmitRegisterStart)
        advanceUntilIdle()

        assertEquals(1, gateway.registerStartCalls)
        assertEquals(AuthPage.REGISTER_OTP, vm.uiState.value.page)
        assertNotNull(vm.uiState.value.registerChallenge)

        // Resend selama cooldown tidak memanggil server
        vm.onEvent(AuthEvent.ResendRegisterOtp)
        advanceUntilIdle()
        assertEquals(0, gateway.resendCalls)

        // Setelah cooldown selesai, resend diperbolehkan
        nowMs += 65_000L
        vm.onEvent(AuthEvent.ResendRegisterOtp)
        advanceUntilIdle()
        assertEquals(1, gateway.resendCalls)

        // Masukkan 6 digit OTP -> langsung auto-verify
        vm.onEvent(AuthEvent.RegisterOtpChanged("123456"))
        advanceUntilIdle()
        assertEquals(1, gateway.verifyCalls)
    }

    @Test
    fun forgotAndResetPasswordReturnsToLoginWithNotice() = runTest(testDispatcher) {
        val gateway = FakeAuthGateway()
        val vm = AuthViewModel(gateway) { nowMs }

        vm.onEvent(AuthEvent.OpenPage(AuthPage.FORGOT))
        vm.onEvent(AuthEvent.ForgotIdentitasChanged("dina@healio.id"))
        vm.onEvent(AuthEvent.SubmitForgotSend)
        advanceUntilIdle()

        assertEquals(1, gateway.forgotCalls)
        assertNotNull(vm.uiState.value.forgotChallenge)

        vm.onEvent(AuthEvent.ForgotOtpChanged("654321"))
        vm.onEvent(AuthEvent.ForgotNewPasswordChanged("Baru12345"))
        vm.onEvent(AuthEvent.ForgotConfirmPasswordChanged("Baru12345"))
        vm.onEvent(AuthEvent.SubmitForgotReset)
        advanceUntilIdle()

        assertEquals(1, gateway.resetCalls)
        assertEquals(AuthPage.LOGIN, vm.uiState.value.page)
        assertNotNull(vm.uiState.value.loginNotice)
    }
}
