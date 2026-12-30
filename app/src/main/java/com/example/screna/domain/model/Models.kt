package com.example.screna.domain.model

/*
 * Model basis pengetahuan & hasil skrining — cermin dari screna-pwa/shared/types.ts.
 * Field opsional dibuat nullable karena Gson tidak menjalankan nilai default Kotlin.
 */

data class KnowledgeBase(
    val version: Int,
    val updatedAt: String?,
    val status: String?,
    val disclaimer: String?,
    val contextFacts: List<ContextFact>?,
    val triageLevels: List<TriageInfo>,
    val diseases: List<DiseaseInfo>,
    val symptoms: List<SymptomInfo>,
    val rules: List<RuleDefinition>,
    /** Konfigurasi jalur pertanyaan & gerbang data-driven (KB v2, dikelola Ahli Pakar S9 & Admin S10 — K13). */
    val pathways: List<PathwayDefinition>? = null,
    /** Modul panduan praktis pencernaan tambahan (KB v2, dikelola Ahli Pakar S9 & Admin S10). */
    val educationGuides: List<EducationGuideDef>? = null,
)

data class MythFactDef(
    val myth: String,
    val fact: String,
)

data class GuideSectionDef(
    val heading: String,
    val summary: String? = null,
    val points: List<String> = emptyList(),
)

data class EducationGuideDef(
    val code: String,
    val category: String,
    val badgeLabel: String,
    val title: String,
    val shortDescription: String,
    val overview: String? = null,
    val readMinutes: Int = 3,
    val sections: List<GuideSectionDef> = emptyList(),
    val mythsVsFacts: List<MythFactDef>? = null,
    val references: List<String>? = null,
)

data class PathwayGate(
    val symptomCode: String? = null,
    val minCf: Double = 0.2,
    val whenNegative: Boolean? = null,
    val painLocations: List<String>? = null,
)

data class PathwayStepDefinition(
    val symptomCode: String,
    val showIf: PathwayGate? = null,
    val isCrossSafety: Boolean? = null,
)

data class PathwayDefinition(
    val code: String,
    val label: String? = null,
    val redFlagPriorityOrder: List<String>? = null,
    val durationChips: List<QuickChip>? = null,
    val riskItemCodes: List<String>? = null,
    val steps: List<PathwayStepDefinition>? = null,
)

data class SymptomOptionDef(
    val id: String,
    val label: String,
    val subtitle: String? = null,
    val cfUser: Double,
    val isHighFever: Boolean? = null,
)

data class ContextFact(
    val code: String,
    val label: String,
    val type: String?,
    val min: Int?,
    val max: Int?,
    val description: String?,
    val quickChips: List<QuickChip>?,
)

data class QuickChip(val label: String, val value: Int)

data class TriageInfo(
    val code: String,
    val name: String,
    val colorHex: String,
    val bgHex: String,
    val timeframe: String,
    val recommendation: String,
    val reminderHours: Int?,
    val dontList: List<String>?,
)

data class DiseaseInfo(
    val code: String,
    val name: String,
    val shortDescription: String?,
    val triageRange: String?,
    val relatedSymptoms: List<String>?,
    val educationDo: List<String>?,
    val educationAvoid: List<String>?,
    val educationSeeDoctor: List<String>?,
    /** Field opsional KB v2 untuk edukasi mendalam tervalidasi Ahli Pakar S9. */
    val overview: String? = null,
    val typicalSymptoms: List<String>? = null,
    val causesAndTriggers: List<String>? = null,
    val emergencySigns: List<String>? = null,
    val mythsVsFacts: List<MythFactDef>? = null,
    val references: List<String>? = null,
)

data class SymptomInfo(
    val code: String,
    val question: String,
    val label: String,
    val explanation: String?,
    val isRedFlag: Boolean,
    val painRegion: String?,
    val complaintCategories: List<String>?,
    /** Field opsional KB v2 (dikelola Ahli Pakar S9): tipe input, opsi CF_user, dan pertanyaan kontekstual per jalur. */
    val answerType: String? = null,
    val promptHint: String? = null,
    val options: List<SymptomOptionDef>? = null,
    val questionsByPathway: Map<String, String>? = null,
    val femaleReproductiveOnly: Boolean? = null,
)

data class RulePremise(
    val clauseGroup: Int,
    val factCode: String,
    val operator: String?,
    val value: String,
)

data class RuleDefinition(
    val code: String,
    val type: String,
    val priority: Int,
    val expression: String?,
    val conclusion: String,
    val conclusionLabel: String?,
    val explanation: String?,
    val premises: List<RulePremise>?,
    /** Bobot CF_pakar (0.0–1.0) dari KB v2 untuk aturan DIAGNOSIS (dikelola Ahli Pakar S9). */
    val cfPakar: Double? = null,
)

data class ScreeningInput(
    val answers: Map<String, Boolean>,
    val durationDays: Int,
    val isVulnerable: Boolean,
    val hasAlarmSigns: Boolean,
)

data class CodeLabel(val code: String, val label: String)

data class FiredRuleTrace(
    val step: Int,
    val code: String,
    val type: String,
    val priority: Int,
    val expression: String,
    val conclusion: String,
    val conclusionLabel: String,
    val explanation: String,
    val matchedFacts: List<String>,
)

data class Education(
    val doList: List<String>,
    val avoidList: List<String>,
    val seeDoctorList: List<String>,
)

data class SuspectedDiseaseMatch(
    val code: String,
    val name: String,
    val shortDescription: String,
    val matchedCount: Int,
    val totalSymptoms: Int,
    val matchPercentage: Int,
    val matchedSymptoms: List<CodeLabel>,
    val education: Education?,
)

data class RedFlagReason(
    val ruleCode: String,
    val label: String,
    val explanation: String,
    val triggeredSymptoms: List<String>,
)

data class ContextSummary(
    val durationDays: Int,
    val isVulnerable: Boolean,
    val hasAlarmSigns: Boolean,
)

data class ScreeningResult(
    val kbVersion: Int,
    val triageCode: String,
    val triage: TriageInfo,
    val allTriageFacts: List<String>,
    val hasRedFlag: Boolean,
    val redFlagReasons: List<RedFlagReason>,
    val triggeredRedFlagSymptoms: List<CodeLabel>,
    val unidentified: Boolean,
    val primarySuspected: SuspectedDiseaseMatch?,
    val suspectedDiseases: List<SuspectedDiseaseMatch>,
    val firedRules: List<FiredRuleTrace>,
    val contextSummary: ContextSummary,
    val notADiagnosisLabel: String = "Ini bukan diagnosis medis",
)
