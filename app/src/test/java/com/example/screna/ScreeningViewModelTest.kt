package com.example.screna

import androidx.lifecycle.SavedStateHandle
import com.example.screna.data.repository.FakeScreeningSessionStore
import com.example.screna.data.repository.ScreeningDraftPayload
import com.example.screna.domain.engine.AnswerOption
import com.example.screna.domain.engine.PainLocationOption
import com.example.screna.domain.engine.ScreeningPathwayCatalog
import com.example.screna.domain.engine.ScreeningSubject
import com.example.screna.domain.engine.SymptomAnswer
import com.example.screna.domain.model.KnowledgeBase
import com.example.screna.ui.screening.ContextFactorCatalog
import com.example.screna.ui.screening.ScreeningEffect
import com.example.screna.ui.screening.ScreeningEvent
import com.example.screna.ui.screening.ScreeningStep
import com.example.screna.ui.screening.ScreeningViewModel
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
        selfDefaults: AppContainer.SelfProfileDefaults = AppContainer.SelfProfileDefaults(
            subject = ScreeningSubject(isSelf = true, label = "Dina", ageYears = 20, gender = "P"),
            isVulnerableManual = false,
            allergyNote = null,
        ),
    ) = ScreeningViewModel(
        loadKnowledgeBase = { kb },
        loadSelfProfile = { selfDefaults },
        sessionStore = store,
        resumeDraftId = resumeDraftId,
        savedStateHandle = savedStateHandle,
    )

    @Test
    fun k13AndK6SingleScreenRedFlagSupportsImmediateErOrContinue() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore()
        val vm = createVm(store)
        advanceUntilIdle()

        // K13: mulai langsung di COMPLAINT (subjek Diri Sendiri default)
        assertEquals(ScreeningStep.COMPLAINT, vm.uiState.value.step)

        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        assertEquals(ScreeningStep.RED_FLAG, vm.uiState.value.step)
        assertEquals(7, vm.uiState.value.redFlags.size) // G17–G21, G23 + G22 (perempuan 20 thn)
        assertEquals("G21", vm.uiState.value.redFlags.first().code)

        // Centang G21 -> K6: banner 119 aktif langsung & draf tersimpan
        vm.onEvent(ScreeningEvent.ToggleRedFlag("G21"))
        advanceUntilIdle()
        assertEquals(ScreeningStep.RED_FLAG, vm.uiState.value.step)
        assertTrue(vm.uiState.value.hasReportedRedFlag)
        assertTrue(store.saveDraftCalls > 0)

        // Tombol "Segera Lihat Panduan IGD" -> langsung S5 (T1) dan commit atomik
        vm.onEvent(ScreeningEvent.SkipRemainingAfterRedFlag)
        advanceUntilIdle()
        assertEquals(ScreeningStep.RESULT, vm.uiState.value.step)
        assertEquals("T1", vm.uiState.value.result?.triageCode)
        assertEquals(1, store.commitCalls)
        assertNull(store.storedDraft)
    }

    @Test
    fun backRemovesPreviousSymptomAnswerAndUpdatesDraft() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore()
        val vm = createVm(store)
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_DIARRHEA))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        assertEquals("G19", vm.uiState.value.redFlags.first().code)

        vm.onEvent(ScreeningEvent.ConfirmRedFlags)
        assertEquals(ScreeningStep.SYMPTOMS, vm.uiState.value.step)
        assertEquals("G09", vm.uiState.value.currentSymptom?.code)

        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("g09_3_5", "3–5 kali", cfUser = 1.0)))
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.symptomIndex)
        assertTrue("G09" in vm.uiState.value.answers)

        vm.onEvent(ScreeningEvent.Back)
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.symptomIndex)
        assertFalse("G09" in vm.uiState.value.answers)
    }

    @Test
    fun cancelDialogSupportsSaveDraftOrDiscard() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore()
        val vm = createVm(store)
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.RequestCancel)
        assertTrue(vm.uiState.value.showCancelDialog)
        var exit1: ScreeningEffect? = null
        val j1 = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { exit1 = vm.effects.first() }
        vm.onEvent(ScreeningEvent.SaveDraftAndExit)
        advanceUntilIdle()
        j1.cancel()
        assertEquals(ScreeningEffect.ExitToHome, exit1)
        assertNotNull(store.storedDraft)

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
    fun resumeDraftRestoresSavedStepAndAnswersIncludingLegacyStepNames() = runTest(testDispatcher) {
        val draft = ScreeningDraftPayload(
            sessionUuid = "draft-uuid-99",
            consentAtIso = "2026-12-20T08:00:00Z",
            stepName = ScreeningStep.CONTEXT.name,
            subject = ScreeningSubject(isSelf = false, label = "Anak", ageYears = 4, gender = "L"),
            selectedCategories = listOf("DIARRHEA"),
            redFlagIndex = 0,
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
        assertTrue(s.effectiveVulnerable) // usia 4 tahun otomatis rentan
        assertEquals(2, s.durationDays)
        assertTrue("G17" in s.answers)
    }

    @Test
    fun k9ServerReEvaluationOverridesLocalTriageAndTriggersKbSync() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore()
        val serverT2 = kb.triageLevels.first { it.code == "T2" }
        store.nextServerResult = com.example.screna.domain.model.ScreeningResult(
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
            contextSummary = com.example.screna.domain.model.ContextSummary(2, false, false),
        )
        var syncedKb = false
        val vm = ScreeningViewModel(
            loadKnowledgeBase = { kb },
            loadSelfProfile = {
                AppContainer.SelfProfileDefaults(
                    subject = ScreeningSubject(isSelf = true, label = "Dina", ageYears = 20, gender = "P"),
                )
            },
            sessionStore = store,
            onSyncKnowledgeBase = { syncedKb = true },
        )
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        vm.onEvent(ScreeningEvent.ToggleRedFlag("G21"))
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
            selectedCategories = listOf(ScreeningPathwayCatalog.CAT_CHEST),
            redFlagIndex = 0,
            symptomIndex = 0,
            durationDays = 7,
            isVulnerable = true,
            hasAlarmSigns = true,
            hasDrugRiskFactor = false,
            answers = mapOf("G17" to SymptomAnswer("no", "Tidak", 0.0)),
            startedAtEpochMs = 1_700_000_000L,
            vulnerableItems = setOf(ContextFactorCatalog.PREGNANT),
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
    }

    @Test
    fun retryCommitSyncSucceedsIdempotentlyWhenConnectionReturns() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore().apply {
            nextCommitOnline = false
            nextCommitServerId = 77L
        }
        val vm = createVm(store = store)
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        vm.onEvent(ScreeningEvent.ToggleRedFlag("G21"))
        vm.onEvent(ScreeningEvent.SkipRemainingAfterRedFlag)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.syncedOnline)
        assertNull(vm.uiState.value.savedServerId)
        assertEquals(1, store.commitCalls)

        store.nextCommitOnline = true
        vm.onEvent(ScreeningEvent.RetryCommitSync)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.syncedOnline)
        assertEquals(77L, vm.uiState.value.savedServerId)
        assertEquals(2, store.commitCalls)
    }

    @Test
    fun t38ProfileAllergyAutoPopulatesE11AndResetsCleanlyOnFamilyAndRestart() = runTest(testDispatcher) {
        val vm = createVm(
            selfDefaults = AppContainer.SelfProfileDefaults(
                subject = ScreeningSubject(isSelf = true, label = "Dina", ageYears = 20, gender = "P"),
                isVulnerableManual = true,
                allergyNote = "Udang dan kacang",
            )
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.hasAllergyHistory)
        assertEquals("Udang dan kacang", vm.uiState.value.allergyNote)
        assertTrue("E11" in vm.uiState.value.effectiveTriggers)

        // Ganti ke anggota keluarga -> tidak mewarisi alergi & kerentanan akun sendiri
        vm.onEvent(ScreeningEvent.SelectFamilySubject(ageYears = 10, gender = "L"))
        assertFalse(vm.uiState.value.hasAllergyHistory)
        assertNull(vm.uiState.value.allergyNote)
        assertFalse(vm.uiState.value.isVulnerableManual)

        // Restart -> kembali ke default profil akun sendiri (bug fix Restart!)
        vm.onEvent(ScreeningEvent.Restart)
        assertTrue(vm.uiState.value.subject.isSelf)
        assertTrue(vm.uiState.value.isVulnerableManual)
        assertTrue(vm.uiState.value.hasAllergyHistory)
        assertEquals("Udang dan kacang", vm.uiState.value.allergyNote)
    }

    @Test
    fun k13PathwayAIsUltraConcise4QuestionsWithGateAndCrossSafetyG16() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore()
        val vm = createVm(store)
        advanceUntilIdle()

        // Langkah 1: Pilih Jalur A (Dada/Ulu Hati) — tanpa layar pembuka redundan!
        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)

        // Langkah 2: 1 Layar Red Flag -> "Tidak ada tanda bahaya"
        assertEquals(ScreeningStep.RED_FLAG, vm.uiState.value.step)
        vm.onEvent(ScreeningEvent.ConfirmRedFlags)
        assertEquals(ScreeningStep.SYMPTOMS, vm.uiState.value.step)

        // Langkah 3: Jalur A hanya menanyakan G01 -> (gerbang lewati G02) -> G05 -> G06 -> G16 (silang)
        val askedCodes = mutableListOf<String>()
        assertEquals("G01", vm.uiState.value.currentSymptom?.code)
        askedCodes.add("G01")
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("g01_0", "0 hari", cfUser = 0.0)))

        // G02 otomatis dilewati gerbang! Langsung ke G05
        assertEquals("G05", vm.uiState.value.currentSymptom?.code)
        askedCodes.add("G05")
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("g05_2", "Mengganggu", cfUser = 1.0)))

        assertEquals("G06", vm.uiState.value.currentSymptom?.code)
        askedCodes.add("G06")
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("g06_2", "Berat", cfUser = 1.0)))

        assertEquals("G16", vm.uiState.value.currentSymptom?.code)
        askedCodes.add("G16")
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("no", "Tidak", cfUser = 0.0)))

        // Langsung ke Langkah 4 (CONTEXT terfokus), tidak ada layar pemicu atau pembuka tambahan!
        assertEquals(ScreeningStep.CONTEXT, vm.uiState.value.step)
        assertEquals(listOf("G01", "G05", "G06", "G16"), askedCodes)
        assertTrue("G02" in vm.uiState.value.skippedSymptomCodes)
        assertTrue("G15" in vm.uiState.value.skippedSymptomCodes)

        // Jalur A hanya menampilkan 3 risiko terfokus (F03_UPPER, F04_NSAID, E10)
        assertEquals(3, vm.uiState.value.activeRiskItems.size)
        val nsaidItem = vm.uiState.value.activeRiskItems.first { it.id == "F04_NSAID" }
        vm.onEvent(ScreeningEvent.ToggleRiskItem(nsaidItem))
        assertTrue(vm.uiState.value.hasDrugRiskFactor)

        vm.onEvent(ScreeningEvent.SetDuration(3))
        vm.onEvent(ScreeningEvent.ConfirmContextAndEvaluate)
        advanceUntilIdle()

        // K13 R05 (G05 + G06 -> P02 80%) + F04 (NSAID) -> T2 Konsultasi Dokter!
        assertEquals(ScreeningStep.RESULT, vm.uiState.value.step)
        assertEquals("P02", vm.uiState.value.result?.primarySuspected?.code)
        assertEquals(80, vm.uiState.value.result?.primarySuspected?.cfPercent)
        assertEquals("T2", vm.uiState.value.result?.triageCode)
    }

    @Test
    fun k13PathwayDUsesPainMapAndTriggersP05T1OnRlqPlusFever() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore()
        val vm = createVm(store)
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_ABDOMINAL))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        vm.onEvent(ScreeningEvent.ConfirmRedFlags)

        // Jalur D masuk Peta Lokasi Nyeri
        assertEquals(ScreeningStep.PATHWAY_OPENER, vm.uiState.value.step)
        vm.onEvent(ScreeningEvent.SelectPainLocation(PainLocationOption.RLQ))
        vm.onEvent(ScreeningEvent.ConfirmPathwayOpener)
        assertEquals(ScreeningStep.SYMPTOMS, vm.uiState.value.step)

        // G16 -> Ya, G15 -> Tidak, G11 -> Demam, G06 -> Ringan
        assertEquals("G16", vm.uiState.value.currentSymptom?.code)
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("yes", "Ya", cfUser = 1.0)))
        assertEquals("G15", vm.uiState.value.currentSymptom?.code)
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("no", "Tidak", cfUser = 0.0)))
        assertEquals("G11", vm.uiState.value.currentSymptom?.code)
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("fever_mid", "37,5–38,4 °C", cfUser = 1.0)))
        assertEquals("G06", vm.uiState.value.currentSymptom?.code)
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("g06_1", "Ringan", cfUser = 0.6)))

        assertEquals(ScreeningStep.CONTEXT, vm.uiState.value.step)
        assertTrue(vm.uiState.value.showLastMealInput) // E09 otomatis tampil karena RLQ + G16=Ya

        vm.onEvent(ScreeningEvent.SetDuration(1))
        vm.onEvent(ScreeningEvent.SetLastMealTime("2-6 jam yang lalu"))
        vm.onEvent(ScreeningEvent.ConfirmContextAndEvaluate)
        advanceUntilIdle()

        assertEquals("P05", vm.uiState.value.result?.primarySuspected?.code)
        assertEquals("T1", vm.uiState.value.result?.triageCode)
        assertEquals("2-6 jam yang lalu", vm.uiState.value.result?.lastMealTime)

        // Verifikasi payload sinkronisasi Wave 2 ke screna-pwa (painLocation, lastMealTime, clinicalMetadata)
        val req = store.lastCommittedRequest
        assertNotNull(req)
        assertEquals(PainLocationOption.RLQ.label, req?.painLocation)
        assertEquals("2-6 jam yang lalu", req?.lastMealTime)
        assertEquals("SELF", req?.clinicalMetadata?.subjectType)
        assertEquals(false, req?.clinicalMetadata?.skippedAfterRedFlag)
        assertTrue((req?.clinicalMetadata?.cfFinal ?: 0.0) > 0.0)
        assertTrue(req?.clinicalMetadata?.suspectedCf?.any { it.code == "P05" } == true)
        assertTrue(req?.clinicalMetadata?.rawAnswers?.containsKey("G16") == true)
    }

    @Test
    fun syncPayloadCapturesFamilySubjectAndK6SkippedAfterRedFlag() = runTest(testDispatcher) {
        val store = FakeScreeningSessionStore()
        val vm = createVm(store)
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectFamilySubject(ageYears = 8, gender = "L"))
        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        vm.onEvent(ScreeningEvent.ToggleRedFlag("G17"))
        vm.onEvent(ScreeningEvent.SkipRemainingAfterRedFlag)
        advanceUntilIdle()

        val req = store.lastCommittedRequest
        assertNotNull(req)
        assertTrue(store.lastCommittedSkippedAfterRedFlag)
        assertEquals("FAMILY", req?.clinicalMetadata?.subjectType)
        assertEquals(8, req?.clinicalMetadata?.subjectAge)
        assertEquals("L", req?.clinicalMetadata?.subjectGender)
        assertEquals(true, req?.clinicalMetadata?.skippedAfterRedFlag)
    }

    @Test
    fun k13OptionalAdditionalComplaintAvoidsRepeatingAlreadyAnsweredSymptoms() = runTest(testDispatcher) {
        val vm = createVm()
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)
        vm.onEvent(ScreeningEvent.ConfirmRedFlags)
        // Jawab seluruh jalur A (G01=0, G05=0, G06=0, G16=0)
        repeat(4) { vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("no", "Tidak", cfUser = 0.0))) }
        assertEquals(ScreeningStep.CONTEXT, vm.uiState.value.step)

        // Ketuk opsi "Punya keluhan pencernaan lain juga?" -> Diare
        vm.onEvent(ScreeningEvent.OpenAdditionalComplaint)
        assertEquals(ScreeningStep.ADDITIONAL_COMPLAINT, vm.uiState.value.step)
        vm.onEvent(ScreeningEvent.SelectAdditionalComplaint(ScreeningPathwayCatalog.CAT_DIARRHEA))
        assertEquals(ScreeningStep.SYMPTOMS, vm.uiState.value.step)
        val secondaryCodes = vm.uiState.value.activeSymptomSteps.map { it.symptom.code }
        assertFalse("G16 tidak boleh diulang di jalur kedua", "G16" in secondaryCodes)
        assertEquals("G09", secondaryCodes.first())
    }

    @Test
    fun kbV2ServerQuestionsPathwaysGatesAndExtraRedFlagsWorkWithoutApkChange() = runTest(testDispatcher) {
        val g24 = com.example.screna.domain.model.SymptomInfo(
            code = "G24",
            question = "Pertanyaan bawaan G24",
            label = "Kambuh setelah kopi/lemak",
            explanation = "Penjelasan G24",
            isRedFlag = false,
            painRegion = "epigastric",
            complaintCategories = listOf("CHEST_EPIGASTRIC"),
            answerType = "INTENSITY_3",
            options = listOf(
                com.example.screna.domain.model.SymptomOptionDef("g24_0", "Tidak", cfUser = 0.0),
                com.example.screna.domain.model.SymptomOptionDef("g24_1", "Ringan", cfUser = 0.6),
                com.example.screna.domain.model.SymptomOptionDef("g24_2", "Berat", cfUser = 1.0),
            ),
            questionsByPathway = mapOf("CHEST_EPIGASTRIC" to "Apakah ulu hati langsung perih setelah kopi?"),
        )
        val g25RedFlag = com.example.screna.domain.model.SymptomInfo(
            code = "G25",
            question = "Apakah muntah berwarna hijau pekat berulang?",
            label = "Muntah hijau berulang",
            explanation = "Tanda bahaya sumbatan usus.",
            isRedFlag = true,
            painRegion = null,
            complaintCategories = listOf("RED_FLAG"),
            answerType = "YES_NO",
        )
        val customPathway = com.example.screna.domain.model.PathwayDefinition(
            code = "CHEST_EPIGASTRIC",
            label = "Dada / Ulu Hati",
            steps = listOf(
                com.example.screna.domain.model.PathwayStepDefinition("G05", showIf = null),
                com.example.screna.domain.model.PathwayStepDefinition(
                    "G24",
                    showIf = com.example.screna.domain.model.PathwayGate("G05", minCf = 0.2),
                ),
            ),
        )
        val kbV2 = kb.copy(
            version = 2,
            symptoms = kb.symptoms + g24 + g25RedFlag,
            pathways = listOf(customPathway),
        )
        val vm = ScreeningViewModel(
            loadKnowledgeBase = { kbV2 },
            loadSelfProfile = { AppContainer.SelfProfileDefaults() },
            sessionStore = FakeScreeningSessionStore(),
        )
        advanceUntilIdle()

        vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(ScreeningPathwayCatalog.CAT_CHEST))
        vm.onEvent(ScreeningEvent.ConfirmComplaints)

        // Red Flag baru G25 dari server otomatis muncul di Langkah 2
        assertTrue("G25 dari KB v2 wajib muncul di daftar Red Flag", vm.uiState.value.redFlags.any { it.code == "G25" })
        vm.onEvent(ScreeningEvent.ConfirmRedFlags)

        // Langkah 3: G05 dijawab aktif -> gerbang G24 terbuka dengan kalimat khusus jalur & opsi CF_user server
        assertEquals("G05", vm.uiState.value.currentSymptom?.code)
        vm.onEvent(ScreeningEvent.AnswerSymptom(AnswerOption("g05_2", "Mengganggu", cfUser = 1.0)))

        assertEquals("G24", vm.uiState.value.currentSymptom?.code)
        assertEquals(
            "Apakah ulu hati langsung perih setelah kopi?",
            vm.uiState.value.currentSymptomStep?.displayQuestion,
        )
        assertEquals(3, vm.uiState.value.currentAnswerType.options.size)
        assertEquals(0.6, vm.uiState.value.currentAnswerType.options[1].cfUser, 0.001)
    }

    @Test
    fun kbV2PainLocationGateAndRiskItemsFollowServerPathway() = runTest(testDispatcher) {
        val abdominalPathway = com.example.screna.domain.model.PathwayDefinition(
            code = ScreeningPathwayCatalog.CAT_ABDOMINAL,
            label = "Nyeri Perut",
            riskItemCodes = listOf("F03_ABDOMEN", "F04_NSAID"),
            steps = listOf(
                com.example.screna.domain.model.PathwayStepDefinition("G16", showIf = null),
                com.example.screna.domain.model.PathwayStepDefinition(
                    "G15",
                    showIf = com.example.screna.domain.model.PathwayGate(
                        symptomCode = "G16",
                        minCf = 0.2,
                        painLocations = listOf("RLQ", "UMBILICAL"),
                    ),
                ),
                com.example.screna.domain.model.PathwayStepDefinition("G11", showIf = null),
                com.example.screna.domain.model.PathwayStepDefinition(
                    "G05",
                    showIf = com.example.screna.domain.model.PathwayGate(
                        symptomCode = "G16",
                        minCf = 0.2,
                        whenNegative = true,
                        painLocations = listOf("EPIGASTRIC"),
                    ),
                ),
            ),
        )
        val kbV2 = kb.copy(version = 2, pathways = listOf(abdominalPathway))

        // Skenario 1: EPIGASTRIC & G16 negatif -> G05 tampil, G15 dilewati
        val epiPlan = ScreeningPathwayCatalog.buildPathwayPlan(
            kb = kbV2,
            category = ScreeningPathwayCatalog.CAT_ABDOMINAL,
            answers = mapOf("G16" to SymptomAnswer("no", "Tidak", 0.0)),
            painLocation = PainLocationOption.EPIGASTRIC,
        )
        assertTrue("G05 wajib tampil pada EPIGASTRIC + G16 negatif", epiPlan.activeSteps.any { it.symptom.code == "G05" })
        assertTrue("G15 wajib dilewati pada EPIGASTRIC + G16 negatif", "G15" in epiPlan.skippedCodes)

        // Skenario 2: RLQ -> G15 tampil, G05 dilewati
        val rlqPlan = ScreeningPathwayCatalog.buildPathwayPlan(
            kb = kbV2,
            category = ScreeningPathwayCatalog.CAT_ABDOMINAL,
            answers = mapOf("G16" to SymptomAnswer("no", "Tidak", 0.0)),
            painLocation = PainLocationOption.RLQ,
        )
        assertTrue("G15 wajib tampil pada lokasi RLQ", rlqPlan.activeSteps.any { it.symptom.code == "G15" })
        assertTrue("G05 wajib dilewati pada lokasi RLQ", "G05" in rlqPlan.skippedCodes)

        // Skenario 3: riskItemCodes dari KB server dihormati
        val riskItems = ScreeningPathwayCatalog.riskItemsForCategory(
            category = ScreeningPathwayCatalog.CAT_ABDOMINAL,
            kb = kbV2,
        )
        assertEquals(listOf("F03_ABDOMEN", "F04_NSAID"), riskItems.map { it.id })
    }
}
