package com.example.healio

import com.example.healio.data.KnowledgeBaseRepository
import com.example.healio.data.remote.HealioApi
import com.example.healio.domain.engine.AnswerType
import com.example.healio.domain.engine.AnswerTypeCatalog
import com.example.healio.domain.engine.CertaintyFactor
import com.example.healio.domain.engine.ClinicalSupplement
import com.example.healio.domain.engine.HybridScreeningEvaluator
import com.example.healio.domain.engine.HybridScreeningInput
import com.example.healio.domain.engine.ScreeningSubject
import com.example.healio.domain.engine.SymptomAnswer
import com.example.healio.domain.model.KnowledgeBase
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Pengujian Certainty Factor (K4), AnswerType (K5), K6 (tanpa early-stop),
 * G21/G22/F04, R20, dan kasus uji klinis TC01–TC13, TC16–TC19, TC21, TC23 (PRD Healio).
 */
class HybridScreeningEvaluatorTest {
    private val gson = Gson()
    private val kbDir = listOf(File("../../kb"), File("../kb"), File("kb"))
        .first { File(it, "knowledge_base.json").exists() }
    private val kb: KnowledgeBase = gson.fromJson(File(kbDir, "knowledge_base.json").readText(), KnowledgeBase::class.java)
    private val evaluator = HybridScreeningEvaluator(kb)

    private fun ans(cf: Double, label: String = if (cf > 0) "Ya" else "Tidak") =
        SymptomAnswer(optionId = "opt", rawLabel = label, cfUser = cf)

    @Test
    fun certaintyFactorMathMatchesPrdFormulas() {
        assertEquals(0.6, CertaintyFactor.combineAnd(listOf(1.0, 0.6, 0.8)), 1e-6)
        assertEquals(1.0, CertaintyFactor.combineOr(listOf(0.0, 0.6, 1.0)), 1e-6)
        assertEquals(0.0, CertaintyFactor.ruleCf(0.19, 0.85), 1e-6)
        assertEquals(0.51, CertaintyFactor.ruleCf(0.6, 0.85), 1e-6)
        // TC19: 0.85 + 0.75 * (1 - 0.85) = 0.9625
        assertEquals(0.9625, CertaintyFactor.combineSequential(0.85, 0.75), 1e-6)
        assertEquals(96, CertaintyFactor.toPercent(0.9625))
    }

    @Test
    fun answerTypeCatalogCoversAllK5Types() {
        assertTrue(AnswerTypeCatalog.forSymptom("G01") is AnswerType.Frequency)
        assertTrue(AnswerTypeCatalog.forSymptom("G05") is AnswerType.Intensity3Level)
        assertTrue(AnswerTypeCatalog.forSymptom("G09") is AnswerType.Frequency)
        assertTrue(AnswerTypeCatalog.forSymptom("G11") is AnswerType.Temperature)
        assertTrue(AnswerTypeCatalog.forSymptom("G12") is AnswerType.Frequency)
        assertTrue(AnswerTypeCatalog.forSymptom("G13") is AnswerType.BristolStool)
        assertTrue(AnswerTypeCatalog.forSymptom("G17") is AnswerType.YesNo)

        val bristol = AnswerTypeCatalog.forSymptom("G13") as AnswerType.BristolStool
        assertEquals(7, bristol.options.size)
        assertEquals(1.0, bristol.options[0].cfUser, 1e-6) // Tipe 1 keras
        assertEquals(1.0, bristol.options[1].cfUser, 1e-6) // Tipe 2 keras
        assertEquals(0.0, bristol.options[3].cfUser, 1e-6) // Tipe 4 normal
    }

    @Test
    fun redFlagSensitivityIs100PercentIncludingG21AndG22() {
        for (code in listOf("G17", "G18", "G19", "G20", "G21", "G22")) {
            val res = evaluator.evaluate(
                HybridScreeningInput(
                    answers = mapOf(code to ans(1.0)),
                    durationDays = 1,
                    isVulnerable = false,
                    hasAlarmSigns = false,
                )
            )
            assertEquals("Red flag $code wajib T1", "T1", res.triageCode)
            assertTrue("Red flag $code wajib hasRedFlag=true", res.hasRedFlag)
        }
    }

    @Test
    fun g22OnlyShownForReproductiveAgeFemales() {
        val female25 = ScreeningSubject(isSelf = true, ageYears = 25, gender = "P")
        val male25 = ScreeningSubject(isSelf = true, ageYears = 25, gender = "L")
        val female60 = ScreeningSubject(isSelf = true, ageYears = 60, gender = "P")

        assertTrue(ClinicalSupplement.redFlagSymptomsFor(kb, female25).any { it.code == "G22" })
        assertFalse(ClinicalSupplement.redFlagSymptomsFor(kb, male25).any { it.code == "G22" })
        assertFalse(ClinicalSupplement.redFlagSymptomsFor(kb, female60).any { it.code == "G22" })
    }

    @Test
    fun k6RedFlagDoesNotStopSuspectedDiseaseCfEvaluation() {
        // Contoh 2 PRD: G19=Ya + diare (G09, G10, G06) -> T1 DAN tetap tampil dugaan P03 96%
        val res = evaluator.evaluate(
            HybridScreeningInput(
                answers = mapOf(
                    "G19" to ans(1.0),
                    "G09" to ans(1.0, "3–5 kali"),
                    "G10" to ans(1.0, "Mengganggu"),
                    "G06" to ans(1.0, "Mual berat"),
                ),
                durationDays = 2,
                isVulnerable = false,
                hasAlarmSigns = false,
            )
        )
        assertEquals("T1", res.triageCode)
        assertTrue(res.hasRedFlag)
        assertEquals("P03", res.primarySuspected?.code)
        assertEquals(96, res.primarySuspected?.cfPercent)
    }

    @Test
    fun tc18DrugRiskFactorF04EscalatesGastritisToT2() {
        val res = evaluator.evaluate(
            HybridScreeningInput(
                answers = mapOf("G05" to ans(1.0), "G06" to ans(1.0), "G07" to ans(1.0)),
                durationDays = 3,
                isVulnerable = false,
                hasAlarmSigns = false,
                hasDrugRiskFactor = true,
            )
        )
        assertEquals("P02", res.primarySuspected?.code)
        assertEquals("T2", res.triageCode)
    }

    @Test
    fun tc19AndTc23CertaintyFactorCombineAndMildSymptom() {
        // TC19: Diare kuat -> CF 0.9625 (96%), T3
        val tc19 = evaluator.evaluate(
            HybridScreeningInput(
                answers = mapOf("G09" to ans(1.0), "G10" to ans(1.0), "G06" to ans(1.0)),
                durationDays = 2,
                isVulnerable = false,
                hasAlarmSigns = false,
            )
        )
        assertEquals("T3", tc19.triageCode)
        assertEquals("P03", tc19.primarySuspected?.code)
        assertEquals(0.9625, tc19.primarySuspected?.cfScore ?: 0.0, 1e-4)

        // TC23: Mulas ringan (0.6) -> R07 = 0.6 * 0.85 = 0.51 (51%), T3
        val tc23 = evaluator.evaluate(
            HybridScreeningInput(
                answers = mapOf("G09" to ans(1.0), "G10" to ans(0.6, "Ringan")),
                durationDays = 1,
                isVulnerable = false,
                hasAlarmSigns = false,
            )
        )
        assertEquals("T3", tc23.triageCode)
        assertEquals("P03", tc23.primarySuspected?.code)
        assertEquals(51, tc23.primarySuspected?.cfPercent)
    }

    @Test
    fun tc13ConflictResolutionPrioritizesT1AndP05() {
        val res = evaluator.evaluate(
            HybridScreeningInput(
                answers = mapOf(
                    "G09" to ans(1.0),
                    "G10" to ans(1.0),
                    "G15" to ans(1.0),
                    "G16" to ans(1.0),
                ),
                durationDays = 1,
                isVulnerable = false,
                hasAlarmSigns = false,
            )
        )
        assertEquals("T1", res.triageCode)
        assertEquals(listOf("P05", "P03"), res.suspectedWithCf.map { it.code })
        assertEquals(90, res.suspectedWithCf[0].cfPercent)
        assertEquals(85, res.suspectedWithCf[1].cfPercent)
    }

    @Test
    fun tc12AndTc21UnidentifiedDefaultR20RespectsVulnerableAge() {
        val tc12 = evaluator.evaluate(
            HybridScreeningInput(
                answers = emptyMap(),
                durationDays = 1,
                isVulnerable = false,
                hasAlarmSigns = false,
                subject = ScreeningSubject(isSelf = true, ageYears = 25, gender = "L"),
            )
        )
        assertTrue(tc12.unidentified)
        assertEquals("T3", tc12.triageCode)

        // TC21: usia 65 otomatis kelompok rentan -> R20 menjadi T2
        val tc21 = evaluator.evaluate(
            HybridScreeningInput(
                answers = emptyMap(),
                durationDays = 1,
                isVulnerable = false,
                hasAlarmSigns = false,
                subject = ScreeningSubject(isSelf = true, ageYears = 65, gender = "L"),
            )
        )
        assertTrue(tc21.unidentified)
        assertEquals("T2", tc21.triageCode)
    }

    @Test
    fun kbSafetyCheckCoversAllRedFlagsG17ToG22() {
        assertTrue(KnowledgeBaseRepository.isSafe(kb))
    }

    @Test
    fun releaseBaseUrlEnforcesHttps() {
        assertEquals("https://api.example.com/", HealioApi.normalizeBaseUrl("api.example.com", allowCleartext = false))
        assertEquals("https://api.example.com/", HealioApi.normalizeBaseUrl("https://api.example.com", allowCleartext = false))
        val rejected = runCatching {
            HealioApi.normalizeBaseUrl("http://10.0.2.2:3000", allowCleartext = false)
        }.isFailure
        assertTrue("Build release wajib menolak cleartext HTTP", rejected)
    }
}
