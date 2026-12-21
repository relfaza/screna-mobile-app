package com.example.healio

import androidx.lifecycle.SavedStateHandle
import com.example.healio.data.repository.FakeScreeningSessionStore
import com.example.healio.data.repository.ScreeningDraftPayload
import com.example.healio.domain.engine.AnswerOption
import com.example.healio.domain.engine.ChestOpenerChoice
import com.example.healio.domain.engine.ScreeningPathwayCatalog
import com.example.healio.domain.engine.ScreeningSubject
import com.example.healio.domain.engine.SymptomAnswer
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.ui.screening.ContextFactorCatalog
import com.example.healio.ui.screening.ScreeningEffect
import com.example.healio.ui.screening.ScreeningEvent
import com.example.healio.ui.screening.ScreeningStep
import com.example.healio.ui.screening.ScreeningViewModel
import com.google.gson.Gson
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
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ScreeningViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val gson = Gson()
    private val kbDir = listOf(File("../../kb"), File("../kb"), File("kb"))
        .first { File(it, "knowledge_base.json").exists() }
    private val kb: KnowledgeBase = gson.fromJson(File(kbDir, "knowledge_base.json").readText(), KnowledgeBase::class.java)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createVm(
        store: FakeScreeningSessionStore = FakeScreeningSessionStore(),
        resumeDraftId: String? = null,
        savedStateHandle: SavedStateHandle? = null,
    ) = ScreeningViewModel(
        loadKnowledgeBase = { kb },
        loadSelfProfile = { ScreeningSubject(isSelf = true, label = "Dina", ageYears = 20, gender = "P") to false },
        sessionStore = store,
        resumeDraftId = resumeDraftId,
        savedStateHandle = savedStateHandle,
    )

    @Test
    fun k6RedFlagContinuesQuestionsAndAllowsSkipToEmergencyS5() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore()
        val vm = createVm(store)
        advanceUntilIdle()

        // K10: SUBJECT -> COMPLAINT (pilih 1 keluhan) -> RED_FLAG (urut sesuai keluhan)
        vm.onEvent(ScreeningEvent.SelectSelfSubject)
        assertEquals(ScreeningStep.COMPLAINT, vm.uiState.value.step)

        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        assertEquals(ScreeningStep.RED_FLAG, vm.uiState.value.step)
        assertEquals(0, vm.uiState.value.redFlagIndex)
        assertEquals("G21", vm.uiState.value.currentRedFlag?.code)

        // Jawab Ya pada G21 -> K6: tidak berhenti, lanjut index 1, banner 119 aktif
        vm.onEvent(ScreeningEvent.AnswerRedFlag(true))
        advanceUntilIdle()
        assertEquals(ScreeningStep.RED_FLAG, vm.uiState.value.step)
        assertEquals(1, vm.uiState.value.redFlagIndex)
        assertTrue(vm.uiState.value.hasReportedRedFlag)
        assertTrue(store.saveDraftCalls > 0)

        // Tombol "Lewati sisa pertanyaan & lihat hasil" -> langsung S5 (T1) dan commit atomik
        vm.onEvent(ScreeningEvent.SkipRemainingAfterRedFlag)
        advanceUntilIdle()
        assertEquals(ScreeningStep.RESULT, vm.uiState.value.step)
        assertEquals("T1", vm.uiState.value.result?.triageCode)
        assertEquals(1, store.commitCalls)
        assertNull(store.storedDraft)
    }

    @Test
    fun backRemovesPreviousAnswerAndUpdatesDraft() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore()
        val vm = createVm(store)
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectSelfSubject)
        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_DIARRHEA))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        // Jalur B mendahulukan G19 (dehidrasi berat)
        assertEquals("G19", vm.uiState.value.currentRedFlag?.code)

        vm.onEvent(ScreeningEvent.AnswerRedFlag(false)) // G19 = Tidak
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.redFlagIndex)
        assertTrue("G19" in vm.uiState.value.answers)

        vm.onEvent(ScreeningEvent.Back)
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.redFlagIndex)
        assertFalse("G19" in vm.uiState.value.answers)
    }

    @Test
    fun cancelDialogSupportsSaveDraftOrDiscard() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore()
        val vm = createVm(store)
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectSelfSubject)
        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        vm.onEvent(ScreeningEvent.AnswerRedFlag(false))
        advanceUntilIdle()

        // Simpan draf & keluar
        vm.onEvent(ScreeningEvent.RequestCancel)
        assertTrue(vm.uiState.value.showCancelDialog)
        var exit1: ScreeningEffect? = null
        val j1 = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { exit1 = vm.effects.first() }
        vm.onEvent(ScreeningEvent.SaveDraftAndExit)
        advanceUntilIdle()
        j1.cancel()
        assertEquals(ScreeningEffect.ExitToHome, exit1)
        assertNotNull(store.storedDraft)

        // Buang draf & keluar
        vm.onEvent(ScreeningEvent.RequestCancel)
        var exit2: ScreeningEffect? = null
        val j2 = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { exit2 = vm.effects.first() }
        vm.onEvent(ScreeningEvent.DiscardDraftAndExit)
        advanceUntilIdle()
        j2.cancel()
        assertEquals(ScreeningEffect.ExitToHome, exit2)
        assertEquals(1, store.discardDraftCalls)
        assertNull(store.storedDraft)
    }

    @Test
    fun resumeDraftRestoresSavedStepAndAnswers() = runTest(testDispatcher) {
        val draft = ScreeningDraftPayload(
            sessionUuid = "draft-uuid-99",
            consentAtIso = "2026-12-20T08:00:00Z",
            stepName = ScreeningStep.CONTEXT.name,
            subject = ScreeningSubject(isSelf = false, label = "Anak", ageYears = 4, gender = "L"),
            selectedCategories = listOf("DIARRHEA"),
            redFlagIndex = 4,
            symptomIndex = 0,
            durationDays = 2,
            isVulnerable = false,
            hasAlarmSigns = false,
            hasDrugRiskFactor = false,
            answers = mapOf("G17" to SymptomAnswer("no", "Tidak", 0.0)),
            startedAtEpochMs = 1_700_000_000L,
        )
        val store = FakeScreeningSessionStore(initialDraft = draft)
        val vm = createVm(store = store, resumeDraftId = "draft-uuid-99")
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals("draft-uuid-99", s.sessionUuid)
        assertEquals(ScreeningStep.CONTEXT, s.step)
        assertEquals(4, s.subject.ageYears)
        assertTrue(s.effectiveVulnerable) // usia 4 tahun otomatis rentan!
        assertEquals(2, s.durationDays)
        assertTrue("G17" in s.answers)
    }

    @Test
    fun k9ServerReEvaluationOverridesLocalTriageAndTriggersKbSync() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore()
        val serverT2 = kb.triageLevels.first { it.code == "T2" }
        store.nextServerResult = com.example.healio.domain.model.ScreeningResult(
            kbVersion = kb.version + 1,
            triageCode = "T2",
            triage = serverT2,
            allTriageFacts = listOf("T2"),
            hasRedFlag = false,
            redFlagReasons = emptyList(),
            triggeredRedFlagSymptoms = emptyList(),
            unidentified = false,
            primarySuspected = null,
            suspectedDiseases = emptyList(),
            firedRules = emptyList(),
            contextSummary = com.example.healio.domain.model.ContextSummary(2, false, false),
        )
        var syncedKb = false
        val vm = ScreeningViewModel(
            loadKnowledgeBase = { kb },
            loadSelfProfile = { ScreeningSubject(isSelf = true, label = "Dina", ageYears = 20, gender = "P") to false },
            sessionStore = store,
            onSyncKnowledgeBase = { syncedKb = true },
        )
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectSelfSubject)
        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        vm.onEvent(ScreeningEvent.AnswerRedFlag(true))
        vm.onEvent(ScreeningEvent.SkipRemainingAfterRedFlag)
        advanceUntilIdle()

        assertEquals("T2", vm.uiState.value.result?.triageCode)
        assertTrue(syncedKb)
        assertNotNull(vm.uiState.value.syncNotice)
    }

    @Test
    fun savedStateHandleRecoversActiveDraftAfterProcessDeath() = runTest(testDispatcher) {
        val draft = ScreeningDraftPayload(
            sessionUuid = "proc-death-uuid-1",
            consentAtIso = "2026-12-20T08:00:00Z",
            stepName = ScreeningStep.COMPLAINT.name,
            subject = ScreeningSubject(isSelf = true, label = "Dina", ageYears = 20, gender = "P"),
            selectedCategories = listOf("GERD"),
            redFlagIndex = 5,
            symptomIndex = 0,
            durationDays = 7,
            isVulnerable = true,
            hasAlarmSigns = true,
            hasDrugRiskFactor = false,
            answers = mapOf("G17" to SymptomAnswer("no", "Tidak", 0.0)),
            startedAtEpochMs = 1_700_000_000L,
            vulnerableItems = setOf(ContextFactorCatalog.PREGNANT),
            alarmSignItems = setOf("DYSPHAGIA"),
        )
        val store = FakeScreeningSessionStore(initialDraft = draft)
        val savedState = SavedStateHandle(mapOf(ScreeningViewModel.KEY_ACTIVE_DRAFT_UUID to "proc-death-uuid-1"))

        val vm = createVm(store = store, resumeDraftId = null, savedStateHandle = savedState)
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals("proc-death-uuid-1", s.sessionUuid)
        assertEquals(ScreeningStep.COMPLAINT, s.step)
        assertEquals(7, s.durationDays)
        assertTrue(s.isVulnerableManual)
        assertTrue(ContextFactorCatalog.PREGNANT in s.selectedVulnerableItems)
        assertTrue("DYSPHAGIA" in s.selectedAlarmSigns)
    }

    @Test
    fun retryCommitSyncSucceedsIdempotentlyWhenConnectionReturns() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore().apply {
            nextCommitOnline = false
            nextCommitServerId = 77L
        }
        val vm = createVm(store = store)
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectSelfSubject)
        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        vm.onEvent(ScreeningEvent.AnswerRedFlag(true))
        vm.onEvent(ScreeningEvent.SkipRemainingAfterRedFlag)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.syncedOnline)
        assertNull(vm.uiState.value.savedServerId)
        assertEquals(1, store.commitCalls)

        // Koneksi kembali -> tekan tombol "Sinkronkan" di S6
        store.nextCommitOnline = true
        vm.onEvent(ScreeningEvent.RetryCommitSync)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.syncedOnline)
        assertEquals(77L, vm.uiState.value.savedServerId)
        assertEquals(2, store.commitCalls)
    }

    @Test
    fun granularContextTogglesDeriveFlagsCorrectly() = runTest(testDispatcher) {
        val vm = createVm()
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectSelfSubject)
        vm.onEvent(ScreeningEvent.ToggleVulnerableItem(ContextFactorCatalog.CHRONIC_DISEASE))
        vm.onEvent(ScreeningEvent.ToggleAlarmSign("DYSPHAGIA"))
        vm.onEvent(ScreeningEvent.ToggleDrugRiskItem("NSAID_ROUTINE"))

        assertTrue(vm.uiState.value.isVulnerableManual)
        assertTrue(vm.uiState.value.hasAlarmSigns)
        assertTrue(vm.uiState.value.hasDrugRiskFactor)

        vm.onEvent(ScreeningEvent.ToggleVulnerableItem(ContextFactorCatalog.CHRONIC_DISEASE))
        vm.onEvent(ScreeningEvent.ToggleAlarmSign("DYSPHAGIA"))
        vm.onEvent(ScreeningEvent.ToggleDrugRiskItem("NSAID_ROUTINE"))

        assertFalse(vm.uiState.value.isVulnerableManual)
        assertFalse(vm.uiState.value.hasAlarmSigns)
        assertFalse(vm.uiState.value.hasDrugRiskFactor)
    }

    @Test
    fun tc30PathwayAGateSkipsDerivedSymptomsWhileKeepingG06AndCrossG16() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore()
        val vm = createVm(store)
        advanceUntilIdle()

        // Jalur A (Dada/Ulu Hati)
        vm.onEvent(ScreeningEvent.SelectSelfSubject)
        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)

        // Lewati seluruh red flag G17–G23 dengan Tidak (termasuk G22 karena Dina 20 tahun perempuan)
        assertEquals(7, vm.uiState.value.redFlags.size)
        assertEquals("G21", vm.uiState.value.redFlags.first().code)
        assertTrue(vm.uiState.value.redFlags.any { it.code == "G23" })
        repeat(vm.uiState.value.redFlags.size) {
            vm.onEvent(ScreeningEvent.AnswerRedFlag(false))
        }
        assertEquals(ScreeningStep.CONTEXT, vm.uiState.value.step)

        vm.onEvent(ScreeningEvent.SetDuration(2))
        vm.onEvent(ScreeningEvent.ConfirmContext)
        assertEquals(ScreeningStep.TRIGGERS, vm.uiState.value.step)
        vm.onEvent(ScreeningEvent.ConfirmTriggers)
        assertEquals(ScreeningStep.PATHWAY_OPENER, vm.uiState.value.step)

        vm.onEvent(ScreeningEvent.SelectChestOpener(ChestOpenerChoice.HEARTBURN))
        vm.onEvent(ScreeningEvent.ConfirmPathwayOpener)
        assertEquals(ScreeningStep.SYMPTOMS, vm.uiState.value.step)

        // TC30: G01 = 0 hari -> lewati G02, G03, G04; langsung ke G05
        val askedCodes = mutableListOf<String>()
        assertEquals("G01", vm.uiState.value.currentSymptom?.code)
        askedCodes.add("G01")
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("0", "0 hari", cfUser = 0.0)))

        // G05 = Tidak ada -> G06 tetap ditanyakan, G07 & G08 dilewati
        assertEquals("G05", vm.uiState.value.currentSymptom?.code)
        askedCodes.add("G05")
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("none", "Tidak ada", cfUser = 0.0)))

        assertEquals("G06", vm.uiState.value.currentSymptom?.code)
        askedCodes.add("G06")
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("none", "Tidak", cfUser = 0.0)))

        // Pertanyaan silang keselamatan G16 tetap ditanyakan
        assertEquals("G16", vm.uiState.value.currentSymptom?.code)
        askedCodes.add("G16")
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("no", "Tidak", cfUser = 0.0)))

        // Masuk layar "Ada keluhan lain juga?"
        assertEquals(ScreeningStep.ADDITIONAL_COMPLAINT, vm.uiState.value.step)
        assertEquals(listOf("G01", "G05", "G06", "G16"), askedCodes)
        val skipped = vm.uiState.value.skippedSymptomCodes
        assertTrue(setOf("G02", "G03", "G04", "G07", "G08").all { it in skipped })

        // Tambah keluhan kedua: Diare (Jalur B) -> tidak boleh mengulang G06, G16, atau pemicu E10
        vm.onEvent(ScreeningEvent.SelectAdditionalComplaint(ScreeningPathwayCatalog.CAT_DIARRHEA))
        assertEquals(ScreeningStep.TRIGGERS, vm.uiState.value.step)
        assertFalse(vm.uiState.value.activeTriggerOptions.any { it.code == "E10" })
        vm.onEvent(ScreeningEvent.ConfirmTriggers)
        assertEquals(ScreeningStep.SYMPTOMS, vm.uiState.value.step)
        val secondaryCodes = vm.uiState.value.activeSymptomSteps.map { it.symptom.code }
        assertFalse("G06 tidak boleh diulang di jalur kedua", "G06" in secondaryCodes)
        assertFalse("G16 tidak boleh diulang di jalur kedua", "G16" in secondaryCodes)
        assertEquals("G09", secondaryCodes.first())
    }
}
