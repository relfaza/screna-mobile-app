package com.example.healio.domain

import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.domain.model.SymptomInfo
import java.util.Calendar

data class ComplaintCategory(val code: String, val label: String, val hint: String, val icon: String)

/** Kategori keluhan utama — sama dengan healio-web/shared/complaints.ts. */
val COMPLAINT_CATEGORIES = listOf(
    ComplaintCategory("CHEST_EPIGASTRIC", "Dada / Ulu Hati", "Panas di dada, perih ulu hati, mual, kembung", "🔥"),
    ComplaintCategory("DIARRHEA", "BAB Cair / Diare", "BAB cair berulang, mulas, demam", "💧"),
    ComplaintCategory("CONSTIPATION", "Sulit BAB / Sembelit", "BAB jarang, feses keras, tidak tuntas", "⏳"),
    ComplaintCategory("ABDOMINAL_PAIN", "Nyeri Perut", "Nyeri perut, nyeri kanan bawah, demam", "⚡"),
)

val RED_FLAG_CODES = listOf("G17", "G18", "G19", "G20")

fun complaintLabel(code: String?): String =
    COMPLAINT_CATEGORIES.firstOrNull { it.code == code }?.label ?: "Keluhan Pencernaan"

/** Tanda bahaya selalu ditanyakan paling awal. */
fun redFlagQuestions(kb: KnowledgeBase): List<SymptomInfo> =
    RED_FLAG_CODES.mapNotNull { code -> kb.symptoms.firstOrNull { it.code == code } }

/** Gejala non-red-flag yang relevan untuk keluhan utama, urut kode. */
fun symptomQuestionsFor(kb: KnowledgeBase, category: String): List<SymptomInfo> =
    kb.symptoms
        .filter { !it.isRedFlag && it.complaintCategories.orEmpty().contains(category) }
        .sortedBy { it.code }

/** Usia < 5 atau ≥ 60 tahun termasuk kelompok rentan (F02). */
fun isVulnerableByAge(birthYear: Int?, currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)): Boolean {
    if (birthYear == null || birthYear <= 0) return false
    val age = currentYear - birthYear
    return age < 5 || age >= 60
}
