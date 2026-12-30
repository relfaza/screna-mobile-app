package com.example.healio.domain.engine

import com.example.healio.domain.model.CodeLabel
import com.example.healio.domain.model.ContextSummary
import com.example.healio.domain.model.Education
import com.example.healio.domain.model.FiredRuleTrace
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.domain.model.RedFlagReason
import com.example.healio.domain.model.RuleDefinition
import com.example.healio.domain.model.RulePremise
import com.example.healio.domain.model.ScreeningInput
import com.example.healio.domain.model.ScreeningResult
import com.example.healio.domain.model.SuspectedDiseaseMatch
import com.example.healio.domain.model.TriageInfo
import kotlin.math.roundToInt

private val TRIAGE_RANK = mapOf("T1" to 1, "T2" to 2, "T3" to 3)
private val RED_FLAG_SYMPTOMS = listOf("G17", "G18", "G19", "G20", "G21", "G22", "G23")

private data class SupplementalRedFlag(
    val code: String,
    val ruleCode: String,
    val label: String,
    val conclusionLabel: String,
    val explanation: String,
)

private val SUPPLEMENTAL_RED_FLAGS = listOf(
    SupplementalRedFlag(
        code = "G21",
        ruleCode = "R02b",
        label = "Nyeri dada berat / curiga kardiak",
        conclusionLabel = "Tanda Bahaya Jantung / Nyeri Dada Berat (Segera ke IGD)",
        explanation = "Nyeri dada berat seperti ditekan disertai penjalaran, sesak napas, atau keringat dingin merupakan tanda bahaya kardiak yang memerlukan evaluasi IGD segera.",
    ),
    SupplementalRedFlag(
        code = "G22",
        ruleCode = "R02c",
        label = "Nyeri perut bawah tajam disertai telat haid / hamil",
        conclusionLabel = "Tanda Bahaya Obstetri / Kehamilan Ektopik (Segera ke IGD)",
        explanation = "Nyeri perut bawah akut pada perempuan usia reproduktif yang disertai keterlambatan haid atau perdarahan jalan lahir memerlukan evaluasi darurat IGD.",
    ),
    SupplementalRedFlag(
        code = "G23",
        ruleCode = "R02d",
        label = "Curiga reaksi alergi berat / anafilaksis",
        conclusionLabel = "Curiga Reaksi Alergi Berat / Anafilaksis (Segera ke IGD)",
        explanation = "Gejala saluran cerna mendadak yang disertai gangguan napas, pembengkakan wajah/bibir, atau penurunan kesadaran adalah kondisi gawat darurat anafilaksis.",
    ),
)
private val SUPPLEMENTAL_BY_CODE = SUPPLEMENTAL_RED_FLAGS.associateBy { it.code }

/** Memori kerja inferensi (fakta awal + fakta turunan). */
class WorkingMemory(input: ScreeningInput) {
    val answers: Map<String, Boolean> = input.answers.toMap()
    val durationDays: Int = input.durationDays.coerceIn(0, 365)
    val isVulnerable: Boolean = input.isVulnerable
    val hasAlarmSigns: Boolean = input.hasAlarmSigns

    val suspectedDiseases = linkedSetOf<String>()
    val triageFacts = linkedSetOf<String>()
    var hasRedFlag = false
    var unidentified = false
    val redFlagReasons = mutableListOf<RedFlagReason>()
    val firedRules = mutableListOf<FiredRuleTrace>()

    fun factValue(code: String): Any? = when {
        code == "F01" -> durationDays
        code == "F02" -> isVulnerable
        code == "F03" -> hasAlarmSigns
        code == "NO_DIAGNOSIS" -> suspectedDiseases.isEmpty()
        code == "NO_RED_FLAG" -> !hasRedFlag
        code.startsWith("P") -> suspectedDiseases.contains(code)
        code.startsWith("T") -> triageFacts.contains(code)
        code.startsWith("G") -> answers[code] == true
        else -> null
    }
}

/** Aturan produksi dengan premis CNF: clauseGroup sama = OR, berbeda = AND. */
class InferenceRule(def: RuleDefinition) {
    val code = def.code
    val type = def.type
    val priority = def.priority
    val expression = def.expression.orEmpty()
    val conclusion = def.conclusion
    val conclusionLabel = def.conclusionLabel ?: def.conclusion
    val explanation = def.explanation.orEmpty()
    val premises: List<RulePremise> = def.premises.orEmpty()
    val order: Int = Regex("(\\d+)").find(code)?.value?.toIntOrNull() ?: 9999

    private fun evaluate(p: RulePremise, wm: WorkingMemory): Boolean {
        val actual = wm.factValue(p.factCode)
        val op = (p.operator ?: "EQ").uppercase()
        val target = p.value
        when (op) {
            "EQ" -> return if (actual is Boolean) actual == target.equals("true", ignoreCase = true)
            else actual.toString() == target
            "NEQ" -> return if (actual is Boolean) actual != target.equals("true", ignoreCase = true)
            else actual.toString() != target
        }
        val numActual = when (actual) {
            is Int -> actual.toDouble()
            is Boolean -> if (actual) 1.0 else 0.0
            else -> null
        } ?: return false
        val numTarget = target.toDoubleOrNull() ?: return false
        return when (op) {
            "GTE" -> numActual >= numTarget
            "GT" -> numActual > numTarget
            "LTE" -> numActual <= numTarget
            "LT" -> numActual < numTarget
            else -> false
        }
    }

    fun matches(wm: WorkingMemory): Boolean {
        if (premises.isEmpty()) return false
        return premises
            .groupBy { if (it.clauseGroup == 0) 1 else it.clauseGroup }
            .values
            .all { group -> group.any { evaluate(it, wm) } }
    }

    /** Fakta yang memenuhi premis; premis negatif diberi awalan "¬" (sama dengan versi web). */
    fun matchedFacts(wm: WorkingMemory): List<String> = premises
        .filter { evaluate(it, wm) }
        .map { p ->
            val op = (p.operator ?: "EQ").uppercase()
            val v = p.value.lowercase()
            val negated = (op == "EQ" && v == "false") || (op == "NEQ" && v == "true")
            if (negated) "¬${p.factCode}" else p.factCode
        }

    fun fire(wm: WorkingMemory) {
        when (type) {
            "RED_FLAG" -> {
                wm.hasRedFlag = true
                wm.triageFacts.add(conclusion.ifBlank { "T1" })
                wm.redFlagReasons.add(RedFlagReason(code, conclusionLabel, explanation, matchedFacts(wm)))
            }
            "DIAGNOSIS" -> wm.suspectedDiseases.add(conclusion)
            "TRIAGE" -> wm.triageFacts.add(conclusion)
            else -> {
                wm.unidentified = true
                wm.triageFacts.add(conclusion.ifBlank { "T3" })
            }
        }
    }
}

/**
 * Mesin inferensi forward chaining Healio (port dari healio-web/shared/forwardChainingEngine.ts).
 * Siklus: MATCH → SELECT (prioritas terkecil, lalu nomor aturan) → ACT, dengan refraksi
 * dan penghentian dini saat red flag T1 terpicu. Triase akhir = tingkat paling mendesak.
 */
class ForwardChainingEngine(kb: KnowledgeBase) {
    private val kbVersion = kb.version
    private val diseases = kb.diseases.associateBy { it.code }
    private val symptoms = kb.symptoms.associateBy { it.code }
    private val triageLevels = kb.triageLevels.associateBy { it.code }
    private val rules: List<InferenceRule> = buildList {
        addAll(kb.rules.map(::InferenceRule))
        val coveredRedFlags = kb.rules
            .filter { it.type == "RED_FLAG" }
            .flatMap { it.premises.orEmpty() }
            .mapTo(HashSet()) { it.factCode.uppercase() }
        for (sup in SUPPLEMENTAL_RED_FLAGS) {
            if (sup.code !in coveredRedFlags) {
                add(
                    InferenceRule(
                        RuleDefinition(
                            code = sup.ruleCode,
                            type = "RED_FLAG",
                            priority = 1,
                            expression = sup.code,
                            conclusion = "T1",
                            conclusionLabel = sup.conclusionLabel,
                            explanation = sup.explanation,
                            premises = listOf(RulePremise(1, sup.code, "EQ", "true")),
                        )
                    )
                )
            }
        }
    }

    fun infer(input: ScreeningInput): ScreeningResult {
        val wm = WorkingMemory(input)
        val executed = mutableSetOf<String>()
        var step = 0

        while (true) {
            val selected = rules
                .filter { it.code !in executed && it.matches(wm) }
                .minWithOrNull(compareBy<InferenceRule> { it.priority }.thenBy { it.order })
                ?: break
            executed.add(selected.code)
            val matched = selected.matchedFacts(wm)
            selected.fire(wm)
            step += 1
            wm.firedRules.add(
                FiredRuleTrace(
                    step, selected.code, selected.type, selected.priority, selected.expression,
                    selected.conclusion, selected.conclusionLabel, selected.explanation, matched,
                )
            )
            if (selected.type == "RED_FLAG" && "T1" in wm.triageFacts) break
        }

        if (wm.suspectedDiseases.isEmpty() && !wm.hasRedFlag && wm.triageFacts.isEmpty()) {
            wm.unidentified = true
            wm.triageFacts.add("T3")
        }

        val sortedTriage = wm.triageFacts.sortedBy { TRIAGE_RANK[it] ?: 9 }
        val finalCode = sortedTriage.firstOrNull() ?: "T3"
        val triage = triageLevels[finalCode] ?: TriageInfo(
            finalCode, finalCode, "#2E7D32", "#E8F5E9", "Pemantauan mandiri",
            "Pantau gejala dan periksakan ke dokter bila memburuk.", 24, emptyList(),
        )

        val suspected = wm.suspectedDiseases.map { code ->
            val d = diseases[code]
            val related = d?.relatedSymptoms.orEmpty()
            val matched = related.filter { wm.answers[it] == true }
            val total = if (related.isEmpty()) 1 else related.size
            SuspectedDiseaseMatch(
                code = code,
                name = d?.name ?: code,
                shortDescription = d?.shortDescription.orEmpty(),
                matchedCount = matched.size,
                totalSymptoms = related.size,
                matchPercentage = (matched.size.toDouble() / total * 100).roundToInt(),
                matchedSymptoms = matched.map { CodeLabel(it, symptoms[it]?.label ?: it) },
                education = d?.let {
                    Education(it.educationDo.orEmpty(), it.educationAvoid.orEmpty(), it.educationSeeDoctor.orEmpty())
                },
            )
        }.sortedWith(
            compareBy<SuspectedDiseaseMatch> { if (it.code == "P05") 0 else 1 }.thenByDescending { it.matchPercentage }
        )

        return ScreeningResult(
            kbVersion = kbVersion,
            triageCode = finalCode,
            triage = triage,
            allTriageFacts = sortedTriage,
            hasRedFlag = wm.hasRedFlag,
            redFlagReasons = wm.redFlagReasons.toList(),
            triggeredRedFlagSymptoms = RED_FLAG_SYMPTOMS.filter { wm.answers[it] == true }
                .map { CodeLabel(it, symptoms[it]?.label ?: SUPPLEMENTAL_BY_CODE[it]?.label ?: it) },
            unidentified = wm.unidentified || suspected.isEmpty(),
            primarySuspected = suspected.firstOrNull(),
            suspectedDiseases = suspected,
            firedRules = wm.firedRules.toList(),
            contextSummary = ContextSummary(wm.durationDays, wm.isVulnerable, wm.hasAlarmSigns),
        )
    }
}
