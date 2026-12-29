package com.example.healio

import com.example.healio.data.NetworkMonitor
import com.example.healio.data.remote.ShareInfoDto
import com.example.healio.data.remote.ShareOptionsDto
import com.example.healio.data.repository.FakeProfileRepository
import com.example.healio.ui.settings.LogoutDialogMode
import com.example.healio.ui.settings.ProfileEvent
import com.example.healio.ui.settings.ProfileViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedToday = LocalDate.of(2026, 12, 20)

    private class FakeNetwork(var online: Boolean = true) : NetworkMonitor {
        override fun isOnline(): Boolean = online
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun sampleShare(id: Long) = ShareInfoDto(
        id = id,
        sessionId = 10L,
        token = "HLO-TOKEN-$id",
        status = "AKTIF",
        doctorId = id,
        doctorName = "dr. Dokter $id",
        options = ShareOptionsDto(true, true, true),
        durasiHari = 3,
        createdAt = "2026-12-20T07:00:00Z",
        expiresAt = "2026-12-23T07:00:00Z",
        revokedAt = null,
        lastOpenedAt = null,
        openCount = 1,
        doctorNote = null,
        doctorNoteAt = null,
    )

    @Test
    fun editProfileRejectsFutureBirthDateAndSavesValidInput() = runTest(testDispatcher) {
        val repo = FakeProfileRepository()
        val vm = ProfileViewModel(repo, FakeNetwork(), todayProvider = { fixedToday })

        // Tanggal lahir di masa depan wajib ditolak
        vm.onEvent(
            ProfileEvent.SubmitEditProfile(
                nama = "Dina Rahma",
                noHp = "0813000004",
                tanggalLahir = "2027-01-01",
                jenisKelamin = "P",
                kelompokRentanManual = false,
            )
        )
        advanceUntilIdle()
        assertTrue("tanggalLahir" in vm.uiState.value.fieldErrors)
        assertNull(repo.lastProfileUpdate)

        // Input valid (termasuk riwayat alergi T38) -> PATCH /users/me berhasil
        vm.onEvent(
            ProfileEvent.SubmitEditProfile(
                nama = "Dina Rahma",
                noHp = "0813000004",
                tanggalLahir = "2006-05-10",
                jenisKelamin = "P",
                kelompokRentanManual = true,
                riwayatAlergi = "Udang, susu sapi",
            )
        )
        advanceUntilIdle()
        assertTrue(vm.uiState.value.fieldErrors.isEmpty())
        assertEquals(2006, repo.lastProfileUpdate?.tahunLahir)
        assertEquals("P", repo.lastProfileUpdate?.jenisKelamin)
        assertEquals("Udang, susu sapi", repo.lastProfileUpdate?.riwayatAlergi)
        assertNotNull(vm.uiState.value.message)
    }

    @Test
    fun changePasswordValidatesStrengthAndSubmitsWhenValid() = runTest(testDispatcher) {
        val repo = FakeProfileRepository()
        val vm = ProfileViewModel(repo, FakeNetwork(), todayProvider = { fixedToday })

        // Sandi tanpa angka & konfirmasi salah -> ditolak
        vm.onEvent(ProfileEvent.SubmitChangePassword("Healio123!", "abcdefgh", "different"))
        advanceUntilIdle()
        assertTrue("passwordBaru" in vm.uiState.value.fieldErrors)
        assertTrue("konfirmasiPassword" in vm.uiState.value.fieldErrors)
        assertEquals(0, repo.changePasswordCalls)

        // Valid
        vm.onEvent(ProfileEvent.SubmitChangePassword("Healio123!", "HealioBaru99!", "HealioBaru99!"))
        advanceUntilIdle()
        assertEquals(1, repo.changePasswordCalls)
        assertTrue(vm.uiState.value.passwordUpdated)
    }

    @Test
    fun activeSharesCanRevokeSingleAndRevokeAll() = runTest(testDispatcher) {
        val repo = FakeProfileRepository(initialShares = listOf(sampleShare(1), sampleShare(2), sampleShare(3)))
        val vm = ProfileViewModel(repo, FakeNetwork(), todayProvider = { fixedToday })

        vm.onEvent(ProfileEvent.LoadActiveShares)
        advanceUntilIdle()
        assertEquals(3, vm.uiState.value.activeShares.size)

        vm.onEvent(ProfileEvent.RevokeShare(1L))
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.activeShares.size)

        vm.onEvent(ProfileEvent.RevokeAllShares)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.activeShares.isEmpty())
        assertEquals(1, repo.revokeAllCalls)
    }

    @Test
    fun deleteAccountRequiresPasswordAndExplicitConfirmation() = runTest(testDispatcher) {
        val repo = FakeProfileRepository()
        val vm = ProfileViewModel(repo, FakeNetwork(), todayProvider = { fixedToday })

        vm.onEvent(ProfileEvent.SubmitDeleteAccount(password = "", confirmed = false))
        advanceUntilIdle()
        assertTrue("password" in vm.uiState.value.fieldErrors)
        assertTrue("confirm" in vm.uiState.value.fieldErrors)
        assertEquals(0, repo.deleteAccountCalls)

        vm.onEvent(ProfileEvent.SubmitDeleteAccount(password = "Healio123!", confirmed = true))
        advanceUntilIdle()
        assertEquals(1, repo.deleteAccountCalls)
    }

    @Test
    fun logoutChecksPendingSyncAndSupportsSyncBeforeSignOut() = runTest(testDispatcher) {
        val repo = FakeProfileRepository(initialPendingSync = 0)
        val vm = ProfileViewModel(repo, FakeNetwork(online = true), todayProvider = { fixedToday })
        advanceUntilIdle()

        // Tanpa pending sync -> konfirmasi standar
        vm.onEvent(ProfileEvent.RequestLogout)
        assertEquals(LogoutDialogMode.STANDARD_CONFIRM, vm.uiState.value.logoutDialog)
        vm.onEvent(ProfileEvent.DismissLogoutDialog)

        // Ada pending sync -> peringatan pending sync + opsi Sinkronkan & Keluar
        repo.setPendingCount(2)
        advanceUntilIdle()
        vm.onEvent(ProfileEvent.RequestLogout)
        assertEquals(LogoutDialogMode.PENDING_SYNC_WARNING, vm.uiState.value.logoutDialog)

        vm.onEvent(ProfileEvent.SyncAndLogout)
        advanceUntilIdle()
        assertEquals(1, repo.syncBeforeLogoutCalls)
        assertEquals(1, repo.logoutCalls)
        assertEquals(LogoutDialogMode.NONE, vm.uiState.value.logoutDialog)
        assertFalse(vm.uiState.value.busy)
    }
}
