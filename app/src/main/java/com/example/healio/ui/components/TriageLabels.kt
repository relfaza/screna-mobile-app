package com.example.healio.ui.components

/**
 * Pemetaan label tampilan ramah orang awam untuk kode triase internal (`T1`, `T2`, `T3`)
 * dan rentang triase edukasi dari Basis Pengetahuan.
 *
 * Kode internal (`T1`/`T2`/`T3`) di mesin inferensi, API, dan `kb/knowledge_base.json`
 * tetap dipertahankan (K8); fungsi ini hanya memformat teks yang ditampilkan ke pasien.
 */

private val TRIAGE_TOKEN_REGEX = Regex("\\b(T1|T2|T3)\\b", RegexOption.IGNORE_CASE)

/** Label singkat untuk badge/chip triase tunggal di seluruh tampilan pasien. */
fun triageLabel(code: String): String = when (code.trim().uppercase()) {
    "T1" -> "IGD"
    "T2" -> "Konsultasi Dokter"
    "T3" -> "Rawat Mandiri"
    else -> code.trim()
}

/** Label lengkap tanpa pengulangan kata untuk ekspor PDF ringkasan skrining. */
fun triageFullLabel(code: String, name: String): String = when (code.trim().uppercase()) {
    "T1" -> "IGD - Gawat Darurat"
    "T2" -> "Konsultasi Dokter"
    "T3" -> "Rawat Mandiri & Pemantauan"
    else -> name.ifBlank { code.trim() }
}

/** Label ramah orang awam untuk rentang triase materi edukasi (mis. "T3 sampai T2" -> "Rawat Mandiri - Dokter"). */
fun triageRangeLabel(rawRange: String, fallback: String = ""): String {
    val trimmed = rawRange.trim()
    if (trimmed.isEmpty()) return fallback
    val normalized = trimmed.lowercase().replace(Regex("\\s+"), " ")
    return when (normalized) {
        "selalu t1", "t1" -> "Segera IGD"
        "t3 sampai t2", "t2 sampai t3" -> "Rawat Mandiri - Dokter"
        "t3 sampai t1", "t1 sampai t3" -> "Rawat Mandiri - IGD"
        "t2 sampai t1", "t1 sampai t2" -> "Dokter - IGD"
        "selalu t2", "t2" -> "Konsultasi Dokter"
        "selalu t3", "t3" -> "Rawat Mandiri"
        else -> TRIAGE_TOKEN_REGEX.replace(trimmed) { match ->
            triageLabel(match.value)
        }
    }
}

/** Tone warna badge untuk rentang triase edukasi: merah tegas bila selalu IGD, cyan untuk lainnya. */
fun triageRangeBadgeTone(rawRange: String): ScrenaBadgeTone {
    val normalized = rawRange.trim().lowercase().replace(Regex("\\s+"), " ")
    return if (normalized == "selalu t1" || normalized == "t1") {
        ScrenaBadgeTone.DANGER
    } else {
        ScrenaBadgeTone.CYAN
    }
}
