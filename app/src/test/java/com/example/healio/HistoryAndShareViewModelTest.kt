package com.example.healio

import com.example.healio.data.NetworkMonitor
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.DoctorDto
import com.example.healio.data.repository.FakeHistoryRepository
import com.example.healio.data.repository.HistorySessionItem
import com.example.healio.ui.history.HistoryDetailEffect
import com.example.healio.ui.history.HistoryDetailEvent
import com.example.healio.ui.history.HistoryDetailViewModel
import com.example.healio.ui.history.HistoryListEvent
import com.example.healio.ui.history.HistoryListViewModel
import com.example.healio.ui.history.PeriodFilter
import com.example.healio.ui.history.ShareWizardEvent
import com.example.healio.ui.history.ShareWizardStep
import com.example.healio.ui.history.ShareWizardViewModel
import com.example.healio.ui.history.TriageFilter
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
class HistoryAndShareViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedNowMs = 1_766_200_000_000L
    private val dayMs = 86_400_000L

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

    private fun makeItem(idx: Int, triage: String, daysAgo: Int) = HistorySessionItem(
        localId = "server_$idx",
        serverId = idx.toLong(),
        createdAtIso = "2026-12-20T07:00:00Z",
        updatedAtEpochMs = fixedNowMs - daysAgo * dayMs,
        complaintCategory = "Keluhan $idx",
        triageCode = triage,
        triageName = triage,
        isRedFlag = triage == "T1",
        primarySuspectedName = "Dugaan $idx",
        kbVersion = 1,
        nextCheckAtIso = null,
        activeShares = 0,
        isPendingSync = false,
    )

    @Test
    fun historyListFiltersByTriagePeriodAndPaginates() = runTest(testDispatcher) {
        val items = (1..20).map { i ->
            val triage = when (i % 3) {
                0 -> "T1"
                1 -> "T2"
                else -> "T3"
            }
            val daysAgo = if (i <= 10) 2 else 20
            makeItem(i, triage, daysAgo)
        }
        val repo = FakeHistoryRepository(initialItems = items)
        val vm = HistoryListViewModel(repo, FakeNetwork(online = true), testDispatcher) { fixedNowMs }

        advanceUntilIdle()

        // Halaman pertama maksimal 15 item (pagination)
        assertEquals(15, vm.uiState.value.items.size)
        assertTrue(vm.uiState.value.hasMore)

        vm.onEvent(HistoryListEvent.LoadMore)
        advanceUntilIdle()
        assertEquals(20, vm.uiState.value.items.size)
        assertFalse(vm.uiState.value.hasMore)

        // Filter T1 + 7 hari terakhir
        vm.onEvent(HistoryListEvent.SelectTriage(TriageFilter.T1))
        vm.onEvent(HistoryListEvent.SelectPeriod(PeriodFilter.DAYS_7))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.items.all { it.triageCode == "T1" && it.updatedAtEpochMs >= fixedNowMs - 7 * dayMs })
    }

    @Test
    fun historyListOfflineKeepsCacheAndShowsBanner() = runTest(testDispatcher) {
        val repo = FakeHistoryRepository(initialItems = listOf(makeItem(1, "T2", 1)))
        val vm = HistoryListViewModel(repo, FakeNetwork(online = false), testDispatcher) { fixedNowMs }
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.items.size)
        assertNotNull(vm.uiState.value.syncBanner)
    }

    @Test
    fun historyDetailHandlesTc14ForbiddenAndDeleteEffect() = runTest(testDispatcher) {
        // TC14: HTTP 403 RBAC
        val forbiddenRepo = FakeHistoryRepository(
            detailProvider = { throw ApiException(403, "Akses ditolak (HTTP 403).") }
        )
        val forbiddenVm = HistoryDetailViewModel(99L, forbiddenRepo) { error("unused") }
        advanceUntilIdle()
        assertTrue(forbiddenVm.uiState.value.isForbidden)
        assertNotNull(forbiddenVm.uiState.value.error)

        // Hapus sesi memicu Deleted effect
        var deletedEffect: HistoryDetailEffect? = null
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            deletedEffect = forbiddenVm.effects.first()
        }
        forbiddenVm.onEvent(HistoryDetailEvent.RequestDelete)
        assertTrue(forbiddenVm.uiState.value.showDeleteDialog)
        forbiddenVm.onEvent(HistoryDetailEvent.ConfirmDelete)
        advanceUntilIdle()
        job.cancel()
        assertEquals(listOf(99L), forbiddenRepo.deleteCalls)
        assertEquals(HistoryDetailEffect.Deleted, deletedEffect)
    }

    @Test
    fun shareWizardOfflineShowsBlockedFallback() = runTest(testDispatcher) {
        val repo = FakeHistoryRepository()
        val vm = ShareWizardViewModel(42L, repo, FakeNetwork(online = false), testDispatcher)
        advanceUntilIdle()

        assertEquals(ShareWizardStep.OFFLINE_BLOCKED, vm.uiState.value.step)
        assertNotNull(vm.uiState.value.error)
    }

    @Test
    fun shareWizardThreeStepFlowWithSearchAndExplicitConsent() = runTest(testDispatcher) {
        val doctors = listOf(
            DoctorDto(10L, "dr. Sari Lestari", "Dokter Umum", "Puskesmas Sleman"),
            DoctorDto(20L, "dr. Hendra Wijaya", "Penyakit Dalam", "RSUD Yogyakarta"),
        )
        val repo = FakeHistoryRepository(doctorsList = doctors)
        val vm = ShareWizardViewModel(42L, repo, FakeNetwork(online = true), testDispatcher)
        advanceUntilIdle()

        // Langkah 1: Cari dokter berdasarkan faskes
        assertEquals(ShareWizardStep.STEP1_DOCTOR, vm.uiState.value.step)
        vm.onEvent(ShareWizardEvent.SearchQueryChanged("RSUD"))
        advanceUntilIdle()
        assertEquals(listOf(20L), vm.uiState.value.filteredDoctors.map { it.id })

        vm.onEvent(ShareWizardEvent.SelectDoctor(20L))
        vm.onEvent(ShareWizardEvent.NextFromStep1)

        // Langkah 2: Data minimization & TTL 7 hari
        assertEquals(ShareWizardStep.STEP2_SCOPE_TTL, vm.uiState.value.step)
        vm.onEvent(ShareWizardEvent.ToggleRuleTrace(false))
        vm.onEvent(ShareWizardEvent.SelectTtlDays(7))
        vm.onEvent(ShareWizardEvent.NextFromStep2)

        // Langkah 3: Explicit consent wajib sebelum submit
        assertEquals(ShareWizardStep.STEP3_CONSENT, vm.uiState.value.step)
        vm.onEvent(ShareWizardEvent.SubmitShare)
        advanceUntilIdle()
        assertNull(vm.uiState.value.createdShare)

        vm.onEvent(ShareWizardEvent.ToggleExplicitConsent(true))
        vm.onEvent(ShareWizardEvent.SubmitShare)
        advanceUntilIdle()

        assertEquals(ShareWizardStep.SUCCESS, vm.uiState.value.step)
        assertEquals(Triple(42L, 20L, 7), repo.lastShareArgs)
        assertTrue(vm.uiState.value.createdShare?.token?.startsWith("HLO-") == true)
    }
}
