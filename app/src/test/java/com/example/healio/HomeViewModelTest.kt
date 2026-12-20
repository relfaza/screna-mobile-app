package com.example.healio

import com.example.healio.data.NetworkMonitor
import com.example.healio.data.repository.EducationItem
import com.example.healio.data.repository.FakeHomeRepository
import com.example.healio.data.repository.HomeSnapshot
import com.example.healio.data.repository.HomeSyncOutcome
import com.example.healio.data.repository.LastSessionSummary
import com.example.healio.data.repository.NotificationItem
import com.example.healio.data.repository.ScreeningDraft
import com.example.healio.ui.home.HomeEffect
import com.example.healio.ui.home.HomeEvent
import com.example.healio.ui.home.HomeViewModel
import com.example.healio.ui.notifications.NotificationEffect
import com.example.healio.ui.notifications.NotificationEvent
import com.example.healio.ui.notifications.NotificationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeNetworkMonitor(var online: Boolean = true) : NetworkMonitor {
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

    private fun sampleSnapshot(withDraft: Boolean = false) = HomeSnapshot(
        lastSession = LastSessionSummary(
            localId = "server_42",
            serverId = 42L,
            createdAtIso = "2026-12-20T07:00:00Z",
            complaintCategory = "Nyeri ulu hati",
            triageCode = "T2",
            triageName = "Perlu Konsultasi Dokter",
            triageColor = "#E08E0B",
            isRedFlag = false,
            primarySuspectedCode = "P02",
            primarySuspectedName = "Gastritis (Maag)",
            isPendingSync = false,
        ),
        activeDraft = if (withDraft) ScreeningDraft("draft-1", "gerd", 1_700_000_000L, "{}") else null,
        educationItems = listOf(
            EducationItem("P01", "GERD", "Asam lambung naik", "T3–T2", listOf("Makan kecil"), listOf("Kopi"), listOf("Muntah darah"), 1)
        ),
        unreadNotifCount = 2,
        pendingSyncCount = 0,
        hasLocalData = true,
    )

    @Test
    fun staleWhileRevalidateRendersCacheAndSyncsOnline() = runTest(testDispatcher) {
        val repo = FakeHomeRepository(initialSnapshot = sampleSnapshot())
        val vm = HomeViewModel("Dina Rahma", repo, FakeNetworkMonitor(online = true))

        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("Dina", state.firstName)
        assertFalse(state.showSkeleton)
        assertNull(state.syncError)
        assertEquals(1, repo.syncCallCount)
        assertEquals(42L, state.snapshot.lastSession?.serverId)
    }

    @Test
    fun offlineShowsBannerKeepsCacheAndAllowsEmergencySheet() = runTest(testDispatcher) {
        val repo = FakeHomeRepository(initialSnapshot = sampleSnapshot())
        val network = FakeNetworkMonitor(online = false)
        val vm = HomeViewModel("Dina", repo, network)

        advanceUntilIdle()

        assertNotNull(vm.uiState.value.syncError)
        assertNotNull(vm.uiState.value.snapshot.lastSession)

        // Tombol darurat 119 tetap 100% aktif saat offline
        vm.onEvent(HomeEvent.OpenEmergencySheet)
        assertTrue(vm.uiState.value.showEmergencySheet)
        vm.onEvent(HomeEvent.DismissEmergencySheet)
        assertFalse(vm.uiState.value.showEmergencySheet)

        // Retry saat kembali online menghapus banner error
        network.online = true
        repo.nextSyncOutcome = HomeSyncOutcome.Synced()
        vm.onEvent(HomeEvent.RetrySync)
        advanceUntilIdle()
        assertNull(vm.uiState.value.syncError)
        assertEquals(2, repo.syncCallCount)
    }

    @Test
    fun startScreeningWithoutDraftNavigatesDirectlyToConsent() = runTest(testDispatcher) {
        val repo = FakeHomeRepository(initialSnapshot = sampleSnapshot(withDraft = false))
        val vm = HomeViewModel("Dina", repo, FakeNetworkMonitor(online = true))
        advanceUntilIdle()

        var received: HomeEffect? = null
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { received = vm.effects.first() }
        vm.onEvent(HomeEvent.StartScreeningClick)
        advanceUntilIdle()
        job.cancel()

        assertFalse(vm.uiState.value.showDraftDialog)
        assertEquals(HomeEffect.NavigateToConsent, received)
    }

    @Test
    fun startScreeningWithDraftPromptsDialogAndSupportsResumeOrDiscard() = runTest(testDispatcher) {
        val repo = FakeHomeRepository(initialSnapshot = sampleSnapshot(withDraft = true))
        val vm = HomeViewModel("Dina", repo, FakeNetworkMonitor(online = true))
        advanceUntilIdle()

        vm.onEvent(HomeEvent.StartScreeningClick)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showDraftDialog)

        // Opsi 1: Lanjutkan draf
        var resumeEffect: HomeEffect? = null
        val job1 = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { resumeEffect = vm.effects.first() }
        vm.onEvent(HomeEvent.ResumeDraft)
        advanceUntilIdle()
        job1.cancel()
        assertFalse(vm.uiState.value.showDraftDialog)
        assertEquals(HomeEffect.NavigateToResumeDraft("draft-1"), resumeEffect)

        // Opsi 2: Mulai baru (hapus draf lokal lalu masuk Consent)
        vm.onEvent(HomeEvent.StartScreeningClick)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showDraftDialog)

        var newEffect: HomeEffect? = null
        val job2 = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { newEffect = vm.effects.first() }
        vm.onEvent(HomeEvent.StartNewDiscardDraft)
        advanceUntilIdle()
        job2.cancel()
        assertEquals(1, repo.discardDraftCallCount)
        assertNull(vm.uiState.value.snapshot.activeDraft)
        assertEquals(HomeEffect.NavigateToConsent, newEffect)
    }

    @Test
    fun tapLastSessionEducationAndNotificationsEmitCorrectEffects() = runTest(testDispatcher) {
        val repo = FakeHomeRepository(initialSnapshot = sampleSnapshot())
        val vm = HomeViewModel("Dina", repo, FakeNetworkMonitor(online = true))
        advanceUntilIdle()

        val effects = mutableListOf<HomeEffect>()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effects.collect { effects.add(it) } }
        vm.onEvent(HomeEvent.OpenLastSession)
        vm.onEvent(HomeEvent.OpenEducation("P01"))
        vm.onEvent(HomeEvent.OpenNotifications)
        advanceUntilIdle()
        job.cancel()

        assertEquals(
            listOf(
                HomeEffect.NavigateToSessionDetail(42L),
                HomeEffect.NavigateToEducationDetail("P01"),
                HomeEffect.NavigateToNotifications,
            ),
            effects,
        )
    }

    @Test
    fun notificationClickMarksReadAndDeepLinksCorrectly() = runTest(testDispatcher) {
        val doctorNote = NotificationItem(
            id = 10L,
            type = "DOCTOR_NOTE",
            title = "Catatan Ahli Pakar",
            message = "Pantau gejala 24 jam.",
            sessionId = 42L,
            isRead = false,
            createdAtIso = "2026-12-20T08:00:00Z",
        )
        val reminder = NotificationItem(
            id = 11L,
            type = "REMINDER",
            title = "Waktunya cek ulang",
            message = "Bagaimana kondisi Anda?",
            sessionId = null,
            isRead = false,
            createdAtIso = "2026-12-20T09:00:00Z",
        )
        val repo = FakeHomeRepository(initialNotifications = listOf(doctorNote, reminder))
        val vm = NotificationViewModel(repo)

        val effects = mutableListOf<NotificationEffect>()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effects.collect { effects.add(it) } }

        vm.onEvent(NotificationEvent.ClickItem(doctorNote))
        vm.onEvent(NotificationEvent.ClickItem(reminder))
        advanceUntilIdle()
        job.cancel()

        assertEquals(listOf(10L, 11L), repo.markedReadIds)
        assertEquals(
            listOf(
                NotificationEffect.OpenSessionDetail(42L),
                NotificationEffect.OpenScreening,
            ),
            effects,
        )
    }
}
