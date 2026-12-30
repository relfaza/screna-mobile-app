package com.example.screna

import com.example.screna.domain.engine.ForwardChainingEngine
import com.example.screna.domain.isVulnerableByAge
import com.example.screna.domain.model.KnowledgeBase
import com.example.screna.domain.model.ScreeningInput
import com.example.screna.domain.redFlagQuestions
import com.example.screna.domain.symptomQuestionsFor
import com.google.gson.Gson
import com.google.gson.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Paritas mesin Kotlin vs mesin TypeScript (screna-pwa) memakai kb/regression_cases.json
 * yang diekspor oleh `npm run export:cases`, ditambah ambang keselamatan klinis.
 */
class ForwardChainingEngineTest {
    private val gson = Gson()
    private val kbDir = listOf(File("../../kb"), File("../kb"), File("kb")).first { File(it, "knowledge_base.json").exists() }
    private val kb: KnowledgeBase = gson.fromJson(File(kbDir, "knowledge_base.json").readText(), KnowledgeBase::class.java)
    private val engine = ForwardChainingEngine(kb)

    private fun input(json: JsonObject): ScreeningInput {
        val answers = json.getAsJsonObject("answers").entrySet().associate { it.key to it.value.asBoolean }
        return ScreeningInput(
            answers = answers,
            durationDays = json.get("durationDays").asInt,
            isVulnerable = json.get("isVulnerable").asBoolean,
            hasAlarmSigns = json.get("hasAlarmSigns").asBoolean,
        )
    }

    private val cases = gson.fromJson(File(kbDir, "regression_cases.json").readText(), JsonObject::class.java)
        .getAsJsonArray("cases").map { it.asJsonObject }

    @Test
    fun knowledgeBaseLoads() {
        assertEquals(20, kb.rules.size)
        assertEquals(20, kb.symptoms.size)
        assertEquals(5, kb.diseases.size)
        assertEquals(3, kb.contextFacts?.size)
    }

    @Test
    fun parityWithTypeScriptEngineOnAll49Cases() {
        assertEquals(49, cases.size)
        for (c in cases) {
            val id = c.get("id").asString
            val exp = c.getAsJsonObject("engineOutput")
            val r = engine.infer(input(c.getAsJsonObject("input")))
            assertEquals("$id triase", exp.get("triageCode").asString, r.triageCode)
            assertEquals("$id red flag", exp.get("hasRedFlag").asBoolean, r.hasRedFlag)
            assertEquals("$id unidentified", exp.get("unidentified").asBoolean, r.unidentified)
            assertEquals("$id aturan", exp.getAsJsonArray("firedRules").map { it.asString }, r.firedRules.map { it.code })
            assertEquals(
                "$id fakta cocok",
                exp.getAsJsonArray("matchedFacts").map { arr -> arr.asJsonArray.map { it.asString } },
                r.firedRules.map { it.matchedFacts },
            )
            assertEquals(
                "$id dugaan",
                exp.getAsJsonArray("suspectedDiseases").map { it.asJsonObject.get("code").asString to it.asJsonObject.get("matchPercentage").asInt },
                r.suspectedDiseases.map { it.code to it.matchPercentage },
            )
        }
    }

    @Test
    fun clinicalSafetyThresholds() {
        val vignettes = cases.filter { it.get("id").asString.startsWith("V") }
        var correct = 0
        var emergency = 0
        var caught = 0
        for (v in vignettes) {
            val expected = v.get("clinicalExpectedTriage").asString
            val r = engine.infer(input(v.getAsJsonObject("input")))
            if (r.triageCode == expected) correct++
            if (expected == "T1") {
                emergency++
                if (r.triageCode == "T1") caught++
            }
        }
        assertEquals("Sensitivitas red flag wajib 100%", emergency, caught)
        assertTrue("Akurasi triase >= 90%", correct * 100.0 / vignettes.size >= 90.0)
    }

    @Test
    fun redFlagStopsEarly() {
        val r = engine.infer(ScreeningInput(mapOf("G17" to true, "G05" to true, "G06" to true, "G07" to true), 2, false, false))
        assertEquals(listOf("R01"), r.firedRules.map { it.code })
        assertEquals("T1", r.triageCode)
        assertTrue(r.suspectedDiseases.isEmpty())
    }

    @Test
    fun durationIsClamped() {
        val r = engine.infer(ScreeningInput(emptyMap(), 9999, false, false))
        assertEquals(365, r.contextSummary.durationDays)
    }

    @Test
    fun questionSelection() {
        assertEquals(listOf("G17", "G18", "G19", "G20"), redFlagQuestions(kb).map { it.code })
        val diarrhea = symptomQuestionsFor(kb, "DIARRHEA").map { it.code }
        assertTrue(diarrhea.containsAll(listOf("G09", "G10")))
        assertFalse(diarrhea.any { it in listOf("G17", "G18", "G19", "G20") })
        assertTrue(isVulnerableByAge(1964, 2026))
        assertFalse(isVulnerableByAge(2006, 2026))
    }

    @Test
    fun supplementalRedFlagsG21G22G23ProduceT1() {
        for ((code, expectedRule) in listOf("G21" to "R02b", "G22" to "R02c", "G23" to "R02d")) {
            val r = engine.infer(ScreeningInput(mapOf(code to true), 1, false, false))
            assertEquals("$code harus T1", "T1", r.triageCode)
            assertTrue("$code harus hasRedFlag", r.hasRedFlag)
            assertEquals("$code harus memicu $expectedRule", listOf(expectedRule), r.firedRules.map { it.code })
            assertTrue("$code harus ada di triggeredRedFlagSymptoms", r.triggeredRedFlagSymptoms.any { it.code == code })
        }
    }
}
