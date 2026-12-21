package com.example.healio.domain.engine

import kotlin.math.roundToInt

/**
 * Perhitungan Certainty Factor (CF) murni sesuai Keputusan K4 & PRD Healio:
 * - Premis AND (∧): min(CF_E1, CF_E2, ...)
 * - Premis OR (∨): max(CF_E1, CF_E2, ...)
 * - Aktivasi aturan dugaan: CF_premis >= 0,2 (ambang MYCIN)
 * - CF satu aturan: CF_aturan = CF_premis * CF_pakar
 * - Kombinasi dua aturan penyakit yang sama: CF_combine = CF1 + CF2 * (1 - CF1)
 *
 * Catatan keselamatan: CF HANYA digunakan untuk peringkat dugaan (R03–R12).
 * Red flag dan triase bersifat deterministik penuh dan TIDAK boleh memakai CF.
 */
object CertaintyFactor {
    const val THRESHOLD: Double = 0.2

    /** Bobot CF_pakar draf sesuai Basis Aturan Klinis Healio v1.0 (PRD). */
    val DEFAULT_EXPERT_CF: Map<String, Double> = mapOf(
        "R03" to 0.85,
        "R04" to 0.75,
        "R05" to 0.75,
        "R06" to 0.70,
        "R07" to 0.85,
        "R08" to 0.75,
        "R08b" to 0.60,
        "R09" to 0.85,
        "R10" to 0.75,
        "R11" to 0.90,
        "R12" to 0.80,
    )

    fun combineAnd(values: List<Double>): Double =
        if (values.isEmpty()) 0.0 else values.min().coerceIn(0.0, 1.0)

    fun combineOr(values: List<Double>): Double =
        if (values.isEmpty()) 0.0 else values.max().coerceIn(0.0, 1.0)

    fun ruleCf(premiseCf: Double, expertCf: Double): Double {
        val p = premiseCf.coerceIn(0.0, 1.0)
        if (p < THRESHOLD) return 0.0
        return (p * expertCf.coerceIn(0.0, 1.0)).coerceIn(0.0, 1.0)
    }

    fun combineSequential(cf1: Double, cf2: Double): Double {
        val a = cf1.coerceIn(0.0, 1.0)
        val b = cf2.coerceIn(0.0, 1.0)
        return (a + b * (1.0 - a)).coerceIn(0.0, 1.0)
    }

    fun toPercent(cf: Double): Int = (cf.coerceIn(0.0, 1.0) * 100.0).roundToInt()
}
