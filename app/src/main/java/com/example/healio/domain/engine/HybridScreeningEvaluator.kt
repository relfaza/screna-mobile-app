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
    /** Faktor pemicu & riwayat alergi E01–E11 (K10). */
    val triggers: Set<String> = emptySet(),
    /** Catatan detail riwayat alergi dari profil pasien (T38, untuk ringkasan IGD/dokter). */
    val allergyNote: String? = null,
    /** E09: jam terakhir makan/minum (khusus Jalur D/IGD, hanya untuk ringkasan IGD). */
    val lastMealTime: String? = null,
    /** Lokasi nyeri perut pada Jalur D (untuk ringkasan IGD/dokter). */
    val painLocation: String? = null,
    /** Gejala turunan yang dilewati gerbang ("tidak ditanyakan", CF = 0). */
    val skippedSymptomCodes: Set<String> = emptySet(),
    /** Keluhan utama & tambahan (K10). */
    val primaryCategory: String? = null,
    val secondaryCategory: String? = null,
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
    val triggers: Set<String> = emptySet(),
    val allergyNote: String? = null,
    val lastMealTime: String? = null,
    val painLocation: String? = null,
    val skippedSymptoms: List<CodeLabel> = emptyList(),
    val triggerEducationTips: List<String> = emptyList(),
    val primaryCategory: String? = null,
    val secondaryCategory: String? = null,
) {
    val triageCode: String get() = baseResult.triageCode
    val triage: TriageInfo get() = baseResult.triage
    val hasRedFlag: Boolean get() = baseResult.hasRedFlag
    val redFlagReasons: List<RedFlagReason> get() = baseResult.redFlagReasons
    val triggeredRedFlagSymptoms: List<CodeLabel> get() = baseResult.triggeredRedFlagSymptoms
    val primarySuspected: HybridSuspectedMatch? get() = suspectedWithCf.firstOrNull()
    val unidentified: Boolean get() = suspectedWithCf.isEmpty() && !hasRedFlag
    val kbVersion: Int get() = baseResult.kbVersion
    val hasAnaphylaxisRedFlag: Boolean get() = triggeredRedFlagSymptoms.any { it.code == "G23" }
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

    val G23_ANAPHYLAXIS = SymptomInfo(
        code = "G23",
        question = "Setelah makan, minum, atau minum obat, apakah muncul bengkak pada bibir/lidah/wajah, biduran atau gatal di banyak bagian tubuh, sesak atau napas berbunyi, suara serak, atau pusing seperti mau pingsan?",
        label = "Reaksi alergi berat (anafilaksis)",
        explanation = "Gejala saluran cerna setelah paparan makanan/obat yang disertai bengkak bibir/lidah, biduran luas, sesak napas, atau pusing berat dapat merupakan reaksi alergi berat (anafilaksis) yang mengancam jiwa dan harus segera ke IGD.",
        isRedFlag = true,
        painRegion = null,
        complaintCategories = listOf("RED_FLAG"),
    )

    /**
     * Urutan tanda bahaya lengkap G17–G21 + G23 (selalu ditanyakan) dan G22 (perempuan usia 12–50).
     * Urutan menyesuaikan keluhan utama (K10) tanpa pernah mengurangi daftar tanda bahaya.
     */
    fun redFlagSymptomsFor(
        kb: KnowledgeBase,
        subject: ScreeningSubject,
        primaryCategory: String? = null,
    ): List<SymptomInfo> {
        val byCode = kb.symptoms.associateBy { it.code }
        val order = ScreeningPathwayCatalog.redFlagOrderFor(primaryCategory, kb)
        val seen = HashSet<String>(order.size + 4)
        val result = ArrayList<SymptomInfo>(order.size + 4)
        for (code in order) {
            seen.add(code)
            val kbSymptom = byCode[code]
            val femaleOnly = kbSymptom?.femaleReproductiveOnly ?: (code == "G22")
            if (femaleOnly && !subject.isReproductiveFemale) continue
            val symptom = when (code) {
                "G21" -> kbSymptom ?: G21_CARDIAC
                "G22" -> kbSymptom ?: G22_OBSTETRIC
                "G23" -> kbSymptom ?: G23_ANAPHYLAXIS
                else -> kbSymptom
            }
            if (symptom != null) result.add(symptom)
        }
        // Data-driven KB v2: tampilkan juga gejala tanda bahaya baru (mis. G24+) yang ditambahkan Ahli Pakar.
        for (extra in kb.symptoms) {
            if (!extra.isRedFlag || !seen.add(extra.code)) continue
            if (extra.femaleReproductiveOnly == true && !subject.isReproductiveFemale) continue
            result.add(extra)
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
        putIfAbsent("G23", ClinicalSupplement.G23_ANAPHYLAXIS)
    }
    private val triageLevels = kb.triageLevels.associateBy { it.code }
    private val redFlagRules: List<RuleDefinition> = kb.rules
        .filter { it.type == "RED_FLAG" }
        .sortedWith(compareBy<RuleDefinition> { it.priority }.thenBy { ruleOrder(it.code) })
    private val diagnosisRules: List<RuleDefinition> = kb.rules
        .filter { it.type == "DIAGNOSIS" }
        .sortedWith(compareBy<RuleDefinition> { it.priority }.thenBy { ruleOrder(it.code) })
    private val triageRules: List<RuleDefinition> = kb.rules
        .filter { it.type == "TRIAGE" }
        .sortedWith(compareBy<RuleDefinition> { it.priority }.thenBy { ruleOrder(it.code) })
    private val kbRuleCodes: Set<String> = kb.rules.mapTo(HashSet()) { it.code }

    fun evaluate(input: HybridScreeningInput): HybridScreeningResult {
        val duration = input.durationDays.coerceIn(0, 365)
        val effectiveVulnerable = input.isVulnerable || input.subject.isVulnerableByAge
        val answers = input.answers
        val triggers = input.triggers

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

        // -------------------- 1. RED FLAG (Prioritas 1, data-driven dari kb.rules + suplemen R02b/R02c/R02d bila KB v1)
        for (rule in redFlagRules) {
            val matched = evaluateDeterministicRule(
                rule = rule,
                answers = answers,
                activeDiseases = emptySet(),
                duration = duration,
                f02 = effectiveVulnerable,
                f03 = input.hasAlarmSigns,
                f04 = input.hasDrugRiskFactor,
                triggers = triggers,
                hasRedFlag = redFlagReasons.isNotEmpty(),
            ) ?: continue
            val triageTarget = rule.conclusion.ifBlank { "T1" }
            val label = rule.conclusionLabel ?: "Red flag (${rule.code})"
            val expl = rule.explanation.orEmpty()
            triageFacts.add(triageTarget)
            redFlagReasons.add(RedFlagReason(rule.code, label, expl, matched))
            recordTrace(rule.code, "RED_FLAG", rule.priority, rule.expression.orEmpty(), triageTarget, label, expl, matched)
        }

        if ("R02b" !in kbRuleCodes && answers["G21"]?.asBoolean == true) {
            val expl = "Nyeri dada berat yang menjalar atau disertai sesak/keringat dingin berisiko kegawatdaruratan jantung (kardiak)."
            triageFacts.add("T1")
            redFlagReasons.add(RedFlagReason("R02b", "Red flag kardiak", expl, listOf("G21")))
            recordTrace("R02b", "RED_FLAG", 1, "G21", "T1", "Gawat Darurat (Curiga Kardiak)", expl, listOf("G21"))
        }

        if ("R02c" !in kbRuleCodes && answers["G22"]?.asBoolean == true) {
            val expl = "Nyeri perut bawah hebat disertai curiga kehamilan atau perdarahan jalan lahir berisiko kegawatdaruratan obstetri."
            triageFacts.add("T1")
            redFlagReasons.add(RedFlagReason("R02c", "Red flag obstetri", expl, listOf("G22")))
            recordTrace("R02c", "RED_FLAG", 1, "G22", "T1", "Gawat Darurat (Curiga Obstetri)", expl, listOf("G22"))
        }

        if ("R02d" !in kbRuleCodes && answers["G23"]?.asBoolean == true) {
            val expl = "Gejala pencernaan setelah makan/minum/obat disertai bengkak bibir/lidah, biduran luas, sesak napas, atau pusing berat berisiko reaksi alergi berat (anafilaksis)."
            triageFacts.add("T1")
            redFlagReasons.add(RedFlagReason("R02d", "Red flag reaksi alergi berat", expl, listOf("G23")))
            recordTrace("R02d", "RED_FLAG", 1, "G23", "T1", "Gawat Darurat (Reaksi Alergi Berat)", expl, listOf("G23"))
        }

        val hasRedFlag = redFlagReasons.isNotEmpty()

        // -------------------- 2. DUGAAN PENYAKIT (Certainty Factor, R03–R12 + R08b — tetap jalan meski ada red flag, K6)
        val combinedCfByDisease = LinkedHashMap<String, Double>()
        for (rule in diagnosisRules) {
            val eval = evaluateDiagnosisRuleCf(rule, answers, triggers) ?: continue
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

        // Suplemen R08b (K10, TC26): G09 ∧ (E01 ∨ E03) → P03, CF_pakar = 0,60 (pemicu tidak membentuk dugaan tanpa G09)
        if ("R08b" !in kbRuleCodes && ("E01" in triggers || "E03" in triggers)) {
            val g09Cf = answers["G09"]?.cfUser ?: 0.0
            val premiseCf = CertaintyFactor.combineAnd(listOf(g09Cf, 1.0))
            val ruleCf = CertaintyFactor.ruleCf(premiseCf, CertaintyFactor.DEFAULT_EXPERT_CF["R08b"] ?: 0.60)
            if (ruleCf > 0.0) {
                val existing = combinedCfByDisease["P03"]
                combinedCfByDisease["P03"] = if (existing == null) ruleCf else CertaintyFactor.combineSequential(existing, ruleCf)
                val matched = buildList {
                    add("G09")
                    if ("E01" in triggers) add("E01")
                    if ("E03" in triggers) add("E03")
                }
                recordTrace(
                    code = "R08b",
                    type = "DIAGNOSIS",
                    priority = 3,
                    expression = "G09 ∧ (E01 ∨ E03)",
                    conclusion = "P03",
                    conclusionLabel = "Dugaan Diare Akut (pemicu makanan/air)",
                    explanation = "BAB cair ≥ 3 kali disertai riwayat makanan berisiko atau air tidak bersih memperkuat dugaan diare akut.",
                    matchedFacts = matched,
                    cfResult = ruleCf,
                )
            }
        }

        // Suplemen aturan K13 ringkas (aktif hanya saat KB lokal masih v1 dan gejala lama yang digabung tidak ditanyakan terpisah):
        if (kb.version < 2) {
            val g01Cf = answers["G01"]?.cfUser ?: 0.0
            val g02Cf = answers["G02"]?.cfUser ?: 0.0
            val g05Cf = answers["G05"]?.cfUser ?: 0.0
            val g06Cf = answers["G06"]?.cfUser ?: 0.0
            val g09Cf = answers["G09"]?.cfUser ?: 0.0
            val g10Cf = answers["G10"]?.cfUser ?: 0.0
            val g11Cf = answers["G11"]?.cfUser ?: 0.0
            val g12Cf = answers["G12"]?.cfUser ?: 0.0
            val g13Cf = answers["G13"]?.cfUser ?: 0.0
            val g14Cf = answers["G14"]?.cfUser ?: 0.0
            val g16Cf = answers["G16"]?.cfUser ?: 0.0

            // K13 R04: G01 sering (≥ 2 hari/minggu) tanpa regurgitasi → P01 (CF 0,65)
            if ("P01" !in combinedCfByDisease && g01Cf >= 1.0 && g02Cf < CertaintyFactor.THRESHOLD &&
                "G03" !in answers && "G04" !in answers
            ) {
                val cf = CertaintyFactor.ruleCf(g01Cf, 0.65)
                combinedCfByDisease["P01"] = cf
                recordTrace(
                    "R04", "DIAGNOSIS", 3, "G01 (≥ 2 hari/minggu)", "P01", "Dugaan GERD",
                    "Sensasi panas/terbakar di dada berulang (≥ 2 hari/minggu) memenuhi ambang Montreal untuk pola GERD.",
                    listOf("G01"), cf,
                )
            }

            // K13 R05: G05 ∧ G06 (mual/begah/cepat kenyang digabung) → P02 (CF 0,80)
            if ("P02" !in combinedCfByDisease && g05Cf >= CertaintyFactor.THRESHOLD &&
                g06Cf >= CertaintyFactor.THRESHOLD && "G07" !in answers && "G08" !in answers
            ) {
                val cf = CertaintyFactor.ruleCf(CertaintyFactor.combineAnd(listOf(g05Cf, g06Cf)), 0.80)
                if (cf > 0.0) {
                    combinedCfByDisease["P02"] = cf
                    recordTrace(
                        "R05", "DIAGNOSIS", 3, "G05 ∧ G06", "P02", "Dugaan Gastritis / Dispepsia",
                        "Nyeri/perih ulu hati disertai mual, kembung/begah, atau cepat kenyang mengarah pada pola gastritis/dispepsia.",
                        listOf("G05", "G06"), cf,
                    )
                }
            } else if ("P02" !in combinedCfByDisease && g05Cf >= 1.0 && "G07" !in answers && "G08" !in answers) {
                // K13 R06: G05 berat (mengganggu aktivitas) → P02 (CF 0,60)
                val cf = CertaintyFactor.ruleCf(g05Cf, 0.60)
                combinedCfByDisease["P02"] = cf
                recordTrace(
                    "R06", "DIAGNOSIS", 3, "G05 (mengganggu aktivitas)", "P02", "Dugaan Gastritis / Dispepsia",
                    "Nyeri/perih ulu hati yang mengganggu aktivitas mengarah pada keluhan gastritis/dispepsia.",
                    listOf("G05"), cf,
                )
            }

            // K13 R08: G09 (BAB cair ≥ 3×/24 jam) tunggal tanpa gejala penyerta → P03 (CF 0,70)
            if ("P03" !in combinedCfByDisease && g09Cf >= 1.0 &&
                g10Cf < CertaintyFactor.THRESHOLD && g11Cf < CertaintyFactor.THRESHOLD && g06Cf < CertaintyFactor.THRESHOLD
            ) {
                val cf = CertaintyFactor.ruleCf(g09Cf, 0.70)
                combinedCfByDisease["P03"] = cf
                recordTrace(
                    "R08", "DIAGNOSIS", 3, "G09 (≥ 3×/24 jam)", "P03", "Dugaan Diare Akut",
                    "BAB cair 3 kali atau lebih dalam 24 jam memenuhi kriteria WHO untuk diare akut.",
                    listOf("G09"), cf,
                )
            }

            // K13 R10: (G13 ∨ G12) ∧ G14 (mengejan/tidak tuntas/begah digabung) → P04 (CF 0,75)
            if ("P04" !in combinedCfByDisease && "G07" !in answers &&
                (g13Cf >= CertaintyFactor.THRESHOLD || g12Cf >= CertaintyFactor.THRESHOLD) &&
                g14Cf >= CertaintyFactor.THRESHOLD
            ) {
                val keyCf = CertaintyFactor.combineOr(listOf(g13Cf, g12Cf))
                val cf = CertaintyFactor.ruleCf(CertaintyFactor.combineAnd(listOf(keyCf, g14Cf)), 0.75)
                if (cf > 0.0) {
                    combinedCfByDisease["P04"] = cf
                    val matched = buildList {
                        if (g13Cf >= CertaintyFactor.THRESHOLD) add("G13")
                        if (g12Cf >= CertaintyFactor.THRESHOLD) add("G12")
                        add("G14")
                    }
                    recordTrace(
                        "R10", "DIAGNOSIS", 3, "(G13 ∨ G12) ∧ G14", "P04", "Dugaan Konstipasi",
                        "Tinja keras atau frekuensi BAB jarang disertai mengejan kuat/tidak tuntas/begah sesuai pola konstipasi.",
                        matched, cf,
                    )
                }
            }

            // K13 R12: G16 ∧ (G11 ∨ G06) (mual/hilang nafsu makan digabung) → P05 (CF 0,80) → T1 IGD
            if ("P05" !in combinedCfByDisease && "G08" !in answers &&
                g16Cf >= CertaintyFactor.THRESHOLD &&
                (g11Cf >= CertaintyFactor.THRESHOLD || g06Cf >= CertaintyFactor.THRESHOLD)
            ) {
                val suppCf = CertaintyFactor.combineOr(listOf(g11Cf, g06Cf))
                val cf = CertaintyFactor.ruleCf(CertaintyFactor.combineAnd(listOf(g16Cf, suppCf)), 0.80)
                if (cf > 0.0) {
                    combinedCfByDisease["P05"] = cf
                    val matched = buildList {
                        add("G16")
                        if (g11Cf >= CertaintyFactor.THRESHOLD) add("G11")
                        if (g06Cf >= CertaintyFactor.THRESHOLD) add("G06")
                    }
                    recordTrace(
                        "R12", "DIAGNOSIS", 2, "G16 ∧ (G11 ∨ G06)", "P05", "Dugaan Apendisitis Akut",
                        "Nyeri perut kanan bawah yang memburuk saat bergerak/ditekan disertai demam atau mual/hilang nafsu makan mengarah pada kecurigaan apendisitis akut.",
                        matched, cf,
                    )
                }
            }
        }

        // Ambang tampilan dugaan: CF_combine >= 0,2
        val activeDiseases = combinedCfByDisease
            .filterValues { it >= CertaintyFactor.THRESHOLD }

        // -------------------- 3. TRIASE DETERMINISTIK (data-driven dari kb.rules + suplemen F04, E02/E05, R21)
        val f02 = effectiveVulnerable
        val f03 = input.hasAlarmSigns
        val f04 = input.hasDrugRiskFactor
        val hasDiarrheaTriggerEscalation = "E02" in triggers || "E05" in triggers
        val activeDiseaseCodes = activeDiseases.keys
        val kbHasF04InTriage = triageRules.any { r -> r.premises.orEmpty().any { it.factCode == "F04" } }
        val kbHasDiarrheaTriggersInTriage = triageRules.any { r ->
            r.premises.orEmpty().any { it.factCode == "E02" || it.factCode == "E05" }
        }

        for (rule in triageRules) {
            if (!kbHasF04InTriage && rule.code == "R15" && f04) continue
            if (!kbHasDiarrheaTriggersInTriage && rule.code == "R17" && hasDiarrheaTriggerEscalation) continue
            val matched = evaluateDeterministicRule(
                rule = rule,
                answers = answers,
                activeDiseases = activeDiseaseCodes,
                duration = duration,
                f02 = f02,
                f03 = f03,
                f04 = f04,
                triggers = triggers,
                hasRedFlag = hasRedFlag,
            ) ?: continue
            val triageTarget = rule.conclusion.ifBlank { "T3" }
            triageFacts.add(triageTarget)
            recordTrace(
                code = rule.code,
                type = "TRIAGE",
                priority = rule.priority,
                expression = rule.expression.orEmpty(),
                conclusion = triageTarget,
                conclusionLabel = rule.conclusionLabel ?: triageLevels[triageTarget]?.name ?: triageTarget,
                explanation = rule.explanation.orEmpty(),
                matchedFacts = matched,
            )
        }

        // Suplemen F04 (NSAID) bila KB masih v1 sehingga R14 di KB belum punya klausa F04 (TC18)
        if (!kbHasF04InTriage && f04 && ("P01" in activeDiseaseCodes || "P02" in activeDiseaseCodes) && "T2" !in triageFacts) {
            val matchedP = buildList {
                if ("P01" in activeDiseaseCodes) add("P01")
                if ("P02" in activeDiseaseCodes) add("P02")
                add("F04")
            }
            triageFacts.add("T2")
            recordTrace(
                "R14", "TRIAGE", 4, "(P01 ∨ P02) ∧ (F01 ≥ 14 ∨ F02 ∨ F03 ∨ F04)", "T2", "Perlu Konsultasi Dokter",
                "Keluhan asam lambung/maag disertai faktor risiko obat NSAID (F04) memerlukan evaluasi dokter.",
                matchedP,
            )
        }

        // Suplemen R16 (K10, TC27–TC28): P03 ∧ (E02 ∨ E05) → T2
        if (!kbHasDiarrheaTriggersInTriage && hasDiarrheaTriggerEscalation && "P03" in activeDiseaseCodes) {
            val matchedTriggers = buildList {
                add("P03")
                if ("E02" in triggers) add("E02")
                if ("E05" in triggers) add("E05")
            }
            val alreadyTracedR16 = traces.any { it.code == "R16" }
            triageFacts.add("T2")
            if (!alreadyTracedR16) {
                recordTrace(
                    code = "R16",
                    type = "TRIAGE",
                    priority = 4,
                    expression = "P03 ∧ (F01 ≥ 3 ∨ G11 ∨ F02 ∨ F03 ∨ E02 ∨ E05)",
                    conclusion = "T2",
                    conclusionLabel = "Perlu Konsultasi Dokter (Diare berisiko / pemicu)",
                    explanation = "Diare yang dialami bersama orang lain yang makan makanan sama (E02) atau muncul setelah konsumsi antibiotik dalam 3 bulan terakhir (E05) perlu dievaluasi dokter.",
                    matchedFacts = matchedTriggers,
                )
            }
        }

        // Suplemen R21 (K10, TC29): E10 ∧ ¬E11 → T2 (reaksi makanan baru perlu dipastikan dokter)
        if ("R21" !in kbRuleCodes && "E10" in triggers && "E11" !in triggers) {
            triageFacts.add("T2")
            recordTrace(
                code = "R21",
                type = "TRIAGE",
                priority = 4,
                expression = "E10 ∧ ¬E11",
                conclusion = "T2",
                conclusionLabel = "Perlu Konsultasi Dokter (Dugaan reaksi makanan baru)",
                explanation = "Keluhan muncul setelah mengonsumsi makanan tertentu (E10) tanpa riwayat diagnosis alergi/intoleransi sebelumnya (¬E11), sehingga perlu dipastikan ke dokter.",
                matchedFacts = listOf("E10", "¬E11"),
            )
        }

        // R20 (Default — K13: T2 bila F02 ∨ F03 ∨ F04, selain itu T3)
        val unidentified = activeDiseases.isEmpty() && !hasRedFlag
        if (unidentified) {
            val defaultTriage = if (f02 || f03 || f04) "T2" else "T3"
            triageFacts.add(defaultTriage)
            val reasons = buildList {
                add("NO_DIAGNOSIS")
                add("NO_RED_FLAG")
                if (f02) add("F02")
                if (f03) add("F03")
                if (f04) add("F04")
            }
            recordTrace(
                "R20", "DEFAULT", 6, "NO_DIAGNOSIS ∧ NO_RED_FLAG", defaultTriage,
                if (defaultTriage == "T2") "Tidak Teridentifikasi · Konsultasi Dokter" else "Tidak Teridentifikasi · Pemantauan Mandiri",
                if (defaultTriage == "T2") "Gejala belum mengarah ke 5 kondisi spesifik, tetapi ada faktor kelompok rentan, tanda waspada, atau risiko obat sehingga disarankan ke dokter."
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

        val triggeredRedFlags = listOf("G17", "G18", "G19", "G20", "G21", "G22", "G23")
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

        val skippedLabels = input.skippedSymptomCodes
            .filter { it !in answers }
            .sorted()
            .map { CodeLabel(it, symptoms[it]?.label ?: it) }

        return HybridScreeningResult(
            baseResult = baseResult,
            suspectedWithCf = suspectedWithCf,
            ruleTraces = traces,
            answerExplanations = answerExplanations,
            hasDrugRiskFactor = f04,
            subject = input.subject,
            triggers = triggers,
            allergyNote = input.allergyNote?.takeIf { it.isNotBlank() },
            lastMealTime = input.lastMealTime?.takeIf { it.isNotBlank() },
            painLocation = input.painLocation?.takeIf { it.isNotBlank() },
            skippedSymptoms = skippedLabels,
            triggerEducationTips = ScreeningPathwayCatalog.triggerEducationTips(triggers),
            primaryCategory = input.primaryCategory,
            secondaryCategory = input.secondaryCategory,
        )
    }

    private data class DiagnosisEval(val ruleCf: Double, val matchedFacts: List<String>)

    /**
     * Evaluasi aturan deterministik (RED_FLAG & TRIAGE) langsung dari kb.rules dalam format CNF:
     * clauseGroup sama = OR, berbeda = AND. Menjamin pembaruan KB dari server langsung berpengaruh (FUNC-01).
     */
    private fun evaluateDeterministicRule(
        rule: RuleDefinition,
        answers: Map<String, SymptomAnswer>,
        activeDiseases: Set<String>,
        duration: Int,
        f02: Boolean,
        f03: Boolean,
        f04: Boolean,
        triggers: Set<String>,
        hasRedFlag: Boolean,
    ): List<String>? {
        val premises = rule.premises.orEmpty()
        if (premises.isEmpty()) return null

        fun factValue(code: String): Any? = when {
            code == "F01" -> duration
            code == "F02" -> f02
            code == "F03" -> f03
            code == "F04" -> f04
            code == "NO_DIAGNOSIS" -> activeDiseases.isEmpty()
            code == "NO_RED_FLAG" -> !hasRedFlag
            code.startsWith("P") -> code in activeDiseases
            code.startsWith("G") -> answers[code]?.asBoolean == true
            code.startsWith("E") -> code in triggers
            else -> null
        }

        fun evalPremise(p: RulePremise): Boolean {
            val actual = factValue(p.factCode)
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

        val grouped = premises.groupBy { if (it.clauseGroup == 0) 1 else it.clauseGroup }
        val matches = grouped.values.all { group -> group.any(::evalPremise) }
        if (!matches) return null

        return premises.filter(::evalPremise).map { p ->
            val op = (p.operator ?: "EQ").uppercase()
            val v = p.value.lowercase()
            val negated = (op == "EQ" && v == "false") || (op == "NEQ" && v == "true")
            if (negated) "¬${p.factCode}" else p.factCode
        }.distinct()
    }

    /**
     * Evaluasi CNF aturan dugaan menggunakan Certainty Factor:
     * - Dalam satu clauseGroup (OR): CF_clause = max(CF_user premis).
     * - Antar clauseGroup (AND): CF_premis = min(CF_clause).
     */
    private fun evaluateDiagnosisRuleCf(
        rule: RuleDefinition,
        answers: Map<String, SymptomAnswer>,
        triggers: Set<String>,
    ): DiagnosisEval? {
        val premises = rule.premises.orEmpty()
        if (premises.isEmpty()) return null

        val grouped = premises.groupBy { if (it.clauseGroup == 0) 1 else it.clauseGroup }
        val clauseCfs = ArrayList<Double>(grouped.size)
        val matched = mutableListOf<String>()

        for (group in grouped.values) {
            val values = ArrayList<Double>(group.size)
            for (p in group) {
                val cf = premiseCf(p, answers, triggers)
                values.add(cf)
                if (cf >= CertaintyFactor.THRESHOLD) matched.add(p.factCode)
            }
            clauseCfs.add(CertaintyFactor.combineOr(values))
        }

        val premiseCf = CertaintyFactor.combineAnd(clauseCfs)
        val expertCf = rule.cfPakar ?: CertaintyFactor.DEFAULT_EXPERT_CF[rule.code] ?: 0.75
        val ruleCf = CertaintyFactor.ruleCf(premiseCf, expertCf)
        if (ruleCf <= 0.0) return null
        return DiagnosisEval(ruleCf, matched.distinct())
    }

    private fun premiseCf(p: RulePremise, answers: Map<String, SymptomAnswer>, triggers: Set<String>): Double {
        val rawCf = if (p.factCode.startsWith("E")) {
            if (p.factCode in triggers) 1.0 else 0.0
        } else {
            answers[p.factCode]?.cfUser ?: 0.0
        }
        val op = (p.operator ?: "EQ").uppercase()
        val negated = (op == "EQ" && p.value.equals("false", ignoreCase = true)) ||
            (op == "NEQ" && p.value.equals("true", ignoreCase = true))
        return if (negated) (1.0 - rawCf) else rawCf
    }

    private fun ruleOrder(code: String): Int =
        Regex("(\\d+)").find(code)?.value?.toIntOrNull() ?: 9999
}
