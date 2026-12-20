package com.example.healio.domain.engine

import androidx.compose.runtime.Immutable
import com.example.healio.domain.model.CodeLabel
import com.example.healio.domain.model.ContextSummary
import com.example.healio.domain.model.Education
import com.example.healio.domain.model.FiredRuleTrace
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.domain.model.RedFlagReason
import com.example.healio.domain.model.RuleDefinition
import com.example.healio.domain.model.RulePremise
import com.example.healio.domain.model.ScreeningResult
import com.example.healio.domain.model.SuspectedDiseaseMatch
import com.example.healio.domain.model.SymptomInfo
import com.example.healio.domain.model.TriageInfo

/** Profil subjek yang sedang diskrining (Diri Sendiri atau Anggota Keluarga/Anak — T09). */
@Immutable
data class ScreeningSubject(
    val isSelf: Boolean = true,
    val label: String = "Diri sendiri",
    val ageYears: Int? = null,
    /** "L" | "P" | null */
    val gender: String? = null,
) {
    /** Usia < 5 atau >= 60 tahun otomatis kelompok rentan (F02). */
    val isVulnerableByAge: Boolean get() = ageYears != null && (ageYears < 5 || ageYears >= 60)

    /** G22 (obstetri/ektopik) hanya ditampilkan pada subjek perempuan usia reproduktif (12–50 tahun). */
    val isReproductiveFemale: Boolean get() = gender == "P" && ageYears != null && ageYears in 12..50
}

@Immutable
data class HybridScreeningInput(
    val answers: Map<String, SymptomAnswer>,
    val durationDays: Int,
    val isVulnerable: Boolean,
    val hasAlarmSigns: Boolean,
    val hasDrugRiskFactor: Boolean = false,
    val subject: ScreeningSubject = ScreeningSubject(),
) {
    /** Konversi O(A) ke peta boolean untuk kompatibilitas API server v1 & tes deterministik. */
    fun toBooleanAnswers(): Map<String, Boolean> = answers.mapValues { (_, v) -> v.asBoolean }
}

/** Ringkasan jawaban untuk bagian "Jawaban Anda" di S5 & S6 dengan sorotan jawaban penentu (K7). */
@Immutable
data class AnswerExplanationItem(
    val code: String,
    val label: String,
    val rawAnswer: String,
    val cfUser: Double,
    val isRedFlag: Boolean,
    val isTriggering: Boolean,
    val triggeringRules: List<String>,
)

@Immutable
data class HybridSuspectedMatch(
    val code: String,
    val name: String,
    val shortDescription: String,
    val cfScore: Double,
    val cfPercent: Int,
    val matchedSymptoms: List<CodeLabel>,
    val education: Education?,
)

@Immutable
data class HybridRuleTrace(
    val step: Int,
    val code: String,
    val type: String,
    val priority: Int,
    val expression: String,
    val conclusion: String,
    val conclusionLabel: String,
    val explanation: String,
    val matchedFacts: List<String>,
    val cfResult: Double?,
)

@Immutable
data class HybridScreeningResult(
    val baseResult: ScreeningResult,
    val suspectedWithCf: List<HybridSuspectedMatch>,
    val ruleTraces: List<HybridRuleTrace>,
    val answerExplanations: List<AnswerExplanationItem>,
    val hasDrugRiskFactor: Boolean,
    val subject: ScreeningSubject,
) {
    val triageCode: String get() = baseResult.triageCode
    val triage: TriageInfo get() = baseResult.triage
    val hasRedFlag: Boolean get() = baseResult.hasRedFlag
    val redFlagReasons: List<RedFlagReason> get() = baseResult.redFlagReasons
    val triggeredRedFlagSymptoms: List<CodeLabel> get() = baseResult.triggeredRedFlagSymptoms
    val primarySuspected: HybridSuspectedMatch? get() = suspectedWithCf.firstOrNull()
    val unidentified: Boolean get() = suspectedWithCf.isEmpty() && !hasRedFlag
    val kbVersion: Int get() = baseResult.kbVersion
}

/**
 * Gejala tambahan Basis Aturan Klinis v1.0 (G21 kardiak & G22 obstetri) yang otomatis dipakai
 * sebagai fallback bila kb/knowledge_base.json lokal belum dinaikkan ke versi berikutnya (T01).
 */
object ClinicalSupplement {
    val G21_CARDIAC = SymptomInfo(
        code = "G21",
        question = "Apakah Anda mengalami nyeri dada berat seperti ditekan/diremas yang menjalar ke lengan, bahu, leher, rahang, atau punggung, atau disertai sesak napas dan keringat dingin?",
        label = "Nyeri dada berat / curiga kardiak",
        explanation = "Nyeri ulu hati atau dada bisa menyerupai asam lambung, tetapi nyeri seperti ditekan disertai sesak atau keringat dingin merupakan tanda bahaya jantung (serangan jantung) yang harus segera ditangani di IGD.",
        isRedFlag = true,
        painRegion = "chest",
        complaintCategories = listOf("CHEST_EPIGASTRIC"),
    )

    val G22_OBSTETRIC = SymptomInfo(
        code = "G22",
        question = "Apakah Anda mengalami nyeri perut bagian bawah yang hebat disertai telat haid/kemungkinan hamil atau perdarahan dari jalan lahir?",
        label = "Nyeri perut bawah hebat + curiga hamil/perdarahan (obstetri)",
        explanation = "Pada perempuan usia reproduktif, nyeri perut bawah hebat disertai telat haid atau perdarahan dapat menandakan kehamilan ektopik atau kegawatdaruratan kandungan yang membutuhkan penanganan IGD segera.",
        isRedFlag = true,
        painRegion = "lower_abdomen",
        complaintCategories = listOf("ABDOMINAL_PAIN"),
    )

    /** Urutan tanda bahaya lengkap G17–G21, ditambah G22 khusus perempuan usia reproduktif. */
    fun redFlagSymptomsFor(kb: KnowledgeBase, subject: ScreeningSubject): List<SymptomInfo> {
        val byCode = kb.symptoms.associateBy { it.code }
        val result = ArrayList<SymptomInfo>(6)
        for (code in listOf("G17", "G18", "G19", "G20")) {
            byCode[code]?.let(result::add)
        }
        result.add(byCode["G21"] ?: G21_CARDIAC)
        if (subject.isReproductiveFemale) {
            result.add(byCode["G22"] ?: G22_OBSTETRIC)
        }
        return result
    }

    /**
     * Memilih gejala non-red-flag untuk multi-select keluhan utama dalam O(S) menggunakan LinkedHashSet.
     * Menjamin G15 & G16 selalu ditanyakan bila ada nyeri perut atau kram/mulas.
     */
    fun adaptiveSymptomsFor(
        kb: KnowledgeBase,
        selectedCategories: Set<String>,
        includeAppendicitisSigns: Boolean = false,
    ): List<SymptomInfo> {
        val seen = LinkedHashSet<String>()
        val selected = mutableListOf<SymptomInfo>()
        val needAppendix = includeAppendicitisSigns || "ABDOMINAL_PAIN" in selectedCategories

        val sorted = kb.symptoms.filter { !it.isRedFlag }.sortedBy { it.code }
        for (symptom in sorted) {
            val cats = symptom.complaintCategories.orEmpty()
            val matchesCategory = cats.any { it in selectedCategories }
            val forcedAppendix = needAppendix && (symptom.code == "G15" || symptom.code == "G16")
            if ((matchesCategory || forcedAppendix) && seen.add(symptom.code)) {
                selected.add(symptom)
            }
        }
        return selected
    }
}

/**
 * Mesin evaluasi Forward Chaining Hybrid + Certainty Factor sesuai Keputusan K4, K5, K6, K7:
 * 1) Red Flag (R01, R02, R02b, R02c): deterministik, prioritas 1, TANPA CF, selalu menghasilkan T1.
 * 2) K6: tidak berhenti dini (no early-stop) — dugaan CF tetap dihitung agar tampil di S5.
 * 3) Dugaan (R03–R12): memakai CF (AND=min, OR=max, aktif >= 0,2, CF_combine berurutan).
 * 4) Triase (R13–R20): deterministik (termasuk F04 NSAID di R14/R15 & R20 T2 bila F02 ∨ F03).
 * 5) Conflict Resolution: urgensi tertinggi menang (T1 > T2 > T3).
 *
 * Kompleksitas waktu: O(R * P) dengan R ≈ 22 aturan dan P ≤ 4 premis (konstan / < 1 ms).
 * ForwardChainingEngine v1 tidak diubah agar paritas 49 kasus TypeScript tetap terjaga 100%.
 */
class HybridScreeningEvaluator(private val kb: KnowledgeBase) {
    private val triageRank = mapOf("T1" to 1, "T2" to 2, "T3" to 3)
    private val diseases = kb.diseases.associateBy { it.code }
    private val symptoms: Map<String, SymptomInfo> = buildMap {
        kb.symptoms.forEach { put(it.code, it) }
        putIfAbsent("G21", ClinicalSupplement.G21_CARDIAC)
        putIfAbsent("G22", ClinicalSupplement.G22_OBSTETRIC)
    }
    private val triageLevels = kb.triageLevels.associateBy { it.code }
    private val diagnosisRules: List<RuleDefinition> = kb.rules
        .filter { it.type == "DIAGNOSIS" }
        .sortedWith(compareBy<RuleDefinition> { it.priority }.thenBy { ruleOrder(it.code) })

    fun evaluate(input: HybridScreeningInput): HybridScreeningResult {
        val duration = input.durationDays.coerceIn(0, 365)
        val effectiveVulnerable = input.isVulnerable || input.subject.isVulnerableByAge
        val answers = input.answers

        val triageFacts = linkedSetOf<String>()
        val redFlagReasons = mutableListOf<RedFlagReason>()
        val traces = mutableListOf<HybridRuleTrace>()
        val symptomToRules = HashMap<String, MutableList<String>>()
        var step = 0

        fun recordTrace(
            code: String,
            type: String,
            priority: Int,
            expression: String,
            conclusion: String,
            conclusionLabel: String,
            explanation: String,
            matchedFacts: List<String>,
            cfResult: Double? = null,
        ) {
            step++
            traces.add(
                HybridRuleTrace(
                    step = step,
                    code = code,
                    type = type,
                    priority = priority,
                    expression = expression,
                    conclusion = conclusion,
                    conclusionLabel = conclusionLabel,
                    explanation = explanation,
                    matchedFacts = matchedFacts,
                    cfResult = cfResult,
                )
            )
            for (fact in matchedFacts) {
                val clean = fact.removePrefix("¬")
                if (clean.startsWith("G")) {
                    symptomToRules.getOrPut(clean) { mutableListOf() }.add(code)
                }
            }
        }

        // -------------------- 1. RED FLAG (Prioritas 1, deterministik, TANPA CF)
        val g17 = answers["G17"]?.asBoolean == true
        val g18 = answers["G18"]?.asBoolean == true
        if (g17 || g18) {
            val matched = buildList { if (g17) add("G17"); if (g18) add("G18") }
            val expl = "Tanda perdarahan saluran cerna atas/bawah merupakan kondisi gawat darurat."
            triageFacts.add("T1")
            redFlagReasons.add(RedFlagReason("R01", "Red flag perdarahan", expl, matched))
            recordTrace("R01", "RED_FLAG", 1, "G17 ∨ G18", "T1", "Gawat Darurat (Perdarahan)", expl, matched)
        }

        val g19 = answers["G19"]?.asBoolean == true
        val g20 = answers["G20"]?.asBoolean == true
        if (g19 || g20) {
            val matched = buildList { if (g19) add("G19"); if (g20) add("G20") }
            val expl = "Dehidrasi berat atau tanda abdomen akut memerlukan penanganan IGD segera."
            triageFacts.add("T1")
            redFlagReasons.add(RedFlagReason("R02", "Red flag dehidrasi berat / abdomen akut", expl, matched))
            recordTrace("R02", "RED_FLAG", 1, "G19 ∨ G20", "T1", "Gawat Darurat (Dehidrasi / Abdomen Akut)", expl, matched)
        }

        val g21 = answers["G21"]?.asBoolean == true
        if (g21) {
            val expl = "Nyeri dada berat yang menjalar atau disertai sesak/keringat dingin berisiko kegawatdaruratan jantung (kardiak)."
            triageFacts.add("T1")
            redFlagReasons.add(RedFlagReason("R02b", "Red flag kardiak", expl, listOf("G21")))
            recordTrace("R02b", "RED_FLAG", 1, "G21", "T1", "Gawat Darurat (Curiga Kardiak)", expl, listOf("G21"))
        }

        val g22 = answers["G22"]?.asBoolean == true
        if (g22) {
            val expl = "Nyeri perut bawah hebat disertai curiga kehamilan atau perdarahan jalan lahir berisiko kegawatdaruratan obstetri."
            triageFacts.add("T1")
            redFlagReasons.add(RedFlagReason("R02c", "Red flag obstetri", expl, listOf("G22")))
            recordTrace("R02c", "RED_FLAG", 1, "G22", "T1", "Gawat Darurat (Curiga Obstetri)", expl, listOf("G22"))
        }

        val hasRedFlag = redFlagReasons.isNotEmpty()

        // -------------------- 2. DUGAAN PENYAKIT (Certainty Factor, R03–R12 — tetap jalan meski ada red flag, K6)
        val combinedCfByDisease = LinkedHashMap<String, Double>()
        for (rule in diagnosisRules) {
            val eval = evaluateDiagnosisRuleCf(rule, answers) ?: continue
            val existing = combinedCfByDisease[rule.conclusion]
            combinedCfByDisease[rule.conclusion] = if (existing == null) {
                eval.ruleCf
            } else {
                CertaintyFactor.combineSequential(existing, eval.ruleCf)
            }
            recordTrace(
                code = rule.code,
                type = "DIAGNOSIS",
                priority = rule.priority,
                expression = rule.expression.orEmpty(),
                conclusion = rule.conclusion,
                conclusionLabel = rule.conclusionLabel ?: diseases[rule.conclusion]?.name ?: rule.conclusion,
                explanation = rule.explanation.orEmpty(),
                matchedFacts = eval.matchedFacts,
                cfResult = eval.ruleCf,
            )
        }

        // Ambang tampilan dugaan: CF_combine >= 0,2
        val activeDiseases = combinedCfByDisease
            .filterValues { it >= CertaintyFactor.THRESHOLD }

        // -------------------- 3. TRIASE DETERMINISTIK (R13–R20, TANPA CF)
        val hasP01 = "P01" in activeDiseases
        val hasP02 = "P02" in activeDiseases
        val hasP03 = "P03" in activeDiseases
        val hasP04 = "P04" in activeDiseases
        val hasP05 = "P05" in activeDiseases
        val hasG11 = answers["G11"]?.asBoolean == true
        val f02 = effectiveVulnerable
        val f03 = input.hasAlarmSigns
        val f04 = input.hasDrugRiskFactor

        if (hasP05) {
            triageFacts.add("T1")
            recordTrace(
                "R13", "TRIAGE", 2, "P05", "T1", "Gawat Darurat (Curiga Apendisitis)",
                "Dugaan apendisitis akut adalah kegawatdaruratan bedah yang wajib segera dievaluasi di IGD.",
                listOf("P05"),
            )
        }

        if (hasP01 || hasP02) {
            val matchedP = buildList { if (hasP01) add("P01"); if (hasP02) add("P02") }
            if (duration >= 14 || f02 || f03 || f04) {
                val reasons = matchedP + buildList {
                    if (duration >= 14) add("F01")
                    if (f02) add("F02")
                    if (f03) add("F03")
                    if (f04) add("F04")
                }
                triageFacts.add("T2")
                recordTrace(
                    "R14", "TRIAGE", 4, "(P01 ∨ P02) ∧ (F01 ≥ 14 ∨ F02 ∨ F03 ∨ F04)", "T2", "Perlu Konsultasi Dokter",
                    "Keluhan asam lambung/maag berlangsung ≥ 14 hari atau disertai faktor risiko/kelompok rentan/NSAID perlu evaluasi dokter.",
                    reasons,
                )
            } else {
                triageFacts.add("T3")
                recordTrace(
                    "R15", "TRIAGE", 5, "(P01 ∨ P02) ∧ F01 < 14 ∧ ¬F02 ∧ ¬F03 ∧ ¬F04", "T3", "Perawatan Mandiri",
                    "Keluhan ringan < 14 hari tanpa faktor risiko dapat dipantau dengan edukasi non-farmakologis.",
                    matchedP + listOf("¬F02", "¬F03", "¬F04"),
                )
            }
        }

        if (hasP03) {
            if (duration >= 3 || hasG11 || f02 || f03) {
                val reasons = buildList {
                    add("P03")
                    if (duration >= 3) add("F01")
                    if (hasG11) add("G11")
                    if (f02) add("F02")
                    if (f03) add("F03")
                }
                triageFacts.add("T2")
                recordTrace(
                    "R16", "TRIAGE", 4, "P03 ∧ (F01 ≥ 3 ∨ G11 ∨ F02 ∨ F03)", "T2", "Perlu Konsultasi Dokter",
                    "Diare ≥ 3 hari, disertai demam, atau pada kelompok rentan memerlukan konsultasi dokter.",
                    reasons,
                )
            } else {
                triageFacts.add("T3")
                recordTrace(
                    "R17", "TRIAGE", 5, "P03 ∧ F01 < 3 ∧ ¬G11 ∧ ¬F02 ∧ ¬F03", "T3", "Perawatan Mandiri",
                    "Diare akut < 3 hari tanpa demam/risiko dapat ditangani dengan hidrasi oral dan pemantauan.",
                    listOf("P03", "¬G11", "¬F02", "¬F03"),
                )
            }
        }

        if (hasP04) {
            if (duration >= 21 || f02 || f03) {
                val reasons = buildList {
                    add("P04")
                    if (duration >= 21) add("F01")
                    if (f02) add("F02")
                    if (f03) add("F03")
                }
                triageFacts.add("T2")
                recordTrace(
                    "R18", "TRIAGE", 4, "P04 ∧ (F01 ≥ 21 ∨ F02 ∨ F03)", "T2", "Perlu Konsultasi Dokter",
                    "Konstipasi ≥ 21 hari atau disertai faktor risiko memerlukan evaluasi dokter.",
                    reasons,
                )
            } else {
                triageFacts.add("T3")
                recordTrace(
                    "R19", "TRIAGE", 5, "P04 ∧ F01 < 21 ∧ ¬F02 ∧ ¬F03", "T3", "Perawatan Mandiri",
                    "Konstipasi < 21 hari tanpa tanda waspada dapat dimulai dengan perbaikan serat, cairan, dan aktivitas.",
                    listOf("P04", "¬F02", "¬F03"),
                )
            }
        }

        // R20 (Default — sesuai Basis Aturan v1.0 & TC21: T2 bila F02 ∨ F03, selain itu T3)
        val unidentified = activeDiseases.isEmpty() && !hasRedFlag
        if (unidentified) {
            val defaultTriage = if (f02 || f03) "T2" else "T3"
            triageFacts.add(defaultTriage)
            val reasons = buildList {
                add("NO_DIAGNOSIS")
                add("NO_RED_FLAG")
                if (f02) add("F02")
                if (f03) add("F03")
            }
            recordTrace(
                "R20", "DEFAULT", 6, "NO_DIAGNOSIS ∧ NO_RED_FLAG", defaultTriage,
                if (defaultTriage == "T2") "Tidak Teridentifikasi · Konsultasi Dokter" else "Tidak Teridentifikasi · Pemantauan Mandiri",
                if (defaultTriage == "T2") "Gejala belum mengarah ke 5 kondisi spesifik, tetapi ada faktor kelompok rentan/tanda waspada sehingga disarankan ke dokter."
                else "Gejala belum mengarah spesifik ke 5 gangguan pencernaan dalam cakupan Screna. Pantau kondisi dan ke dokter bila memburuk.",
                reasons,
            )
        }

        // -------------------- 4. CONFLICT RESOLUTION (T1 > T2 > T3)
        val sortedTriage = triageFacts.sortedBy { triageRank[it] ?: 9 }
        val finalTriageCode = sortedTriage.firstOrNull() ?: "T3"
        val triageInfo = triageLevels[finalTriageCode] ?: TriageInfo(
            finalTriageCode, finalTriageCode, "#2E7D32", "#E8F5E9",
            "Pemantauan mandiri", "Pantau gejala dan periksakan ke dokter bila memburuk.", 24, emptyList(),
        )

        val suspectedWithCf = activeDiseases.entries.map { (code, cf) ->
            val d = diseases[code]
            val related = d?.relatedSymptoms.orEmpty()
            val matched = related.filter { answers[it]?.asBoolean == true }
            HybridSuspectedMatch(
                code = code,
                name = d?.name ?: code,
                shortDescription = d?.shortDescription.orEmpty(),
                cfScore = cf,
                cfPercent = CertaintyFactor.toPercent(cf),
                matchedSymptoms = matched.map { CodeLabel(it, symptoms[it]?.label ?: it) },
                education = d?.let {
                    Education(it.educationDo.orEmpty(), it.educationAvoid.orEmpty(), it.educationSeeDoctor.orEmpty())
                },
            )
        }.sortedWith(
            compareBy<HybridSuspectedMatch> { if (it.code == "P05") 0 else 1 }
                .thenByDescending { it.cfScore }
        )

        val triggeredRedFlags = listOf("G17", "G18", "G19", "G20", "G21", "G22")
            .filter { answers[it]?.asBoolean == true }
            .map { CodeLabel(it, symptoms[it]?.label ?: it) }

        val answerExplanations = answers.entries
            .sortedBy { it.key }
            .map { (code, ans) ->
                val info = symptoms[code]
                val rules = symptomToRules[code].orEmpty().distinct()
                AnswerExplanationItem(
                    code = code,
                    label = info?.label ?: code,
                    rawAnswer = ans.rawLabel,
                    cfUser = ans.cfUser,
                    isRedFlag = info?.isRedFlag == true,
                    isTriggering = rules.isNotEmpty() && ans.asBoolean,
                    triggeringRules = rules,
                )
            }

        val compatSuspected = suspectedWithCf.map { s ->
            SuspectedDiseaseMatch(
                code = s.code,
                name = s.name,
                shortDescription = s.shortDescription,
                matchedCount = s.matchedSymptoms.size,
                totalSymptoms = diseases[s.code]?.relatedSymptoms?.size ?: s.matchedSymptoms.size,
                matchPercentage = s.cfPercent,
                matchedSymptoms = s.matchedSymptoms,
                education = s.education,
            )
        }

        val compatTraces = traces.map { t ->
            FiredRuleTrace(
                step = t.step,
                code = t.code,
                type = t.type,
                priority = t.priority,
                expression = t.expression,
                conclusion = t.conclusion,
                conclusionLabel = t.conclusionLabel,
                explanation = t.explanation,
                matchedFacts = t.matchedFacts,
            )
        }

        val baseResult = ScreeningResult(
            kbVersion = kb.version,
            triageCode = finalTriageCode,
            triage = triageInfo,
            allTriageFacts = sortedTriage,
            hasRedFlag = hasRedFlag,
            redFlagReasons = redFlagReasons,
            triggeredRedFlagSymptoms = triggeredRedFlags,
            unidentified = unidentified,
            primarySuspected = compatSuspected.firstOrNull(),
            suspectedDiseases = compatSuspected,
            firedRules = compatTraces,
            contextSummary = ContextSummary(duration, effectiveVulnerable, f03),
        )

        return HybridScreeningResult(
            baseResult = baseResult,
            suspectedWithCf = suspectedWithCf,
            ruleTraces = traces,
            answerExplanations = answerExplanations,
            hasDrugRiskFactor = f04,
            subject = input.subject,
        )
    }

    private data class DiagnosisEval(val ruleCf: Double, val matchedFacts: List<String>)

    /**
     * Evaluasi CNF aturan dugaan menggunakan Certainty Factor:
     * - Dalam satu clauseGroup (OR): CF_clause = max(CF_user premis).
     * - Antar clauseGroup (AND): CF_premis = min(CF_clause).
     */
    private fun evaluateDiagnosisRuleCf(
        rule: RuleDefinition,
        answers: Map<String, SymptomAnswer>,
    ): DiagnosisEval? {
        val premises = rule.premises.orEmpty()
        if (premises.isEmpty()) return null

        val grouped = premises.groupBy { if (it.clauseGroup == 0) 1 else it.clauseGroup }
        val clauseCfs = ArrayList<Double>(grouped.size)
        val matched = mutableListOf<String>()

        for (group in grouped.values) {
            val values = ArrayList<Double>(group.size)
            for (p in group) {
                val cf = premiseCf(p, answers)
                values.add(cf)
                if (cf >= CertaintyFactor.THRESHOLD) matched.add(p.factCode)
            }
            clauseCfs.add(CertaintyFactor.combineOr(values))
        }

        val premiseCf = CertaintyFactor.combineAnd(clauseCfs)
        val expertCf = CertaintyFactor.DEFAULT_EXPERT_CF[rule.code] ?: 0.75
        val ruleCf = CertaintyFactor.ruleCf(premiseCf, expertCf)
        if (ruleCf <= 0.0) return null
        return DiagnosisEval(ruleCf, matched.distinct())
    }

    private fun premiseCf(p: RulePremise, answers: Map<String, SymptomAnswer>): Double {
        val rawCf = answers[p.factCode]?.cfUser ?: 0.0
        val op = (p.operator ?: "EQ").uppercase()
        val negated = (op == "EQ" && p.value.equals("false", ignoreCase = true)) ||
            (op == "NEQ" && p.value.equals("true", ignoreCase = true))
        return if (negated) (1.0 - rawCf) else rawCf
    }

    private fun ruleOrder(code: String): Int =
        Regex("(\\d+)").find(code)?.value?.toIntOrNull() ?: 9999
}
