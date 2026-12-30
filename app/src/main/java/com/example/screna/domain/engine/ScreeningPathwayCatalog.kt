package com.example.screna.domain.engine

import androidx.compose.runtime.Immutable
import com.example.screna.domain.model.KnowledgeBase
import com.example.screna.domain.model.PathwayDefinition
import com.example.screna.domain.model.QuickChip
import com.example.screna.domain.model.SymptomInfo

/** Pilihan pertanyaan pembuka Jalur A (dipertahankan untuk kompatibilitas draf lama K10; tidak dipakai di K13). */
enum class ChestOpenerChoice(val title: String, val subtitle: String) {
    HEARTBURN("Panas / terbakar di dada", "Sensasi panas naik di belakang tulang dada (heartburn)"),
    EPIGASTRIC("Perih / nyeri di ulu hati", "Perih, nyeri, atau melilit di perut bagian atas tengah"),
    BOTH("Keduanya", "Panas di dada sekaligus perih atau tidak nyaman di ulu hati"),
}

/** Pilihan lokasi nyeri pada Jalur D (Nyeri Perut) — mengatur urutan & mengisi ringkasan IGD. */
enum class PainLocationOption(val code: String, val label: String, val hint: String) {
    EPIGASTRIC("EPIGASTRIC", "Ulu hati (atas tengah)", "Tepat di bawah tulang dada"),
    UMBILICAL("UMBILICAL", "Sekitar pusar", "Bagian tengah perut"),
    RLQ("RLQ", "Perut kanan bawah", "Antara pusar dan pinggul kanan"),
    LLQ("LLQ", "Perut kiri bawah", "Antara pusar dan pinggul kiri"),
    DIFFUSE("DIFFUSE", "Menyebar / seluruh perut", "Terasa di beberapa bagian perut sekaligus"),
}

/** Opsi faktor pemicu & riwayat alergi (E01–E11) sesuai K10/K13. */
@Immutable
data class TriggerOption(
    val code: String,
    val title: String,
    val description: String,
    val timeframeNote: String = "Dalam 3 hari terakhir",
)

/** Kategori fakta yang diubah oleh item risiko penentu triase di Langkah 4 (K13). */
enum class RiskBucket {
    ALARM_F03,
    DRUG_RISK_F04,
    TRIGGER_E,
}

/** Item risiko terfokus per jalur yang benar-benar mengubah keputusan triase T2 vs T3 (K13). */
@Immutable
data class PathwayRiskItem(
    val id: String,
    val bucket: RiskBucket,
    val title: String,
    val description: String,
    val triggerCode: String? = null,
)

/** Satu langkah gejala pada jalur aktif beserta teks pertanyaan yang disesuaikan jalur. */
@Immutable
data class PathwaySymptomStep(
    val symptom: SymptomInfo,
    val displayQuestion: String,
)

/** Hasil resolusi jalur gejala: daftar pertanyaan aktif + daftar kode yang dilewati gerbang ("tidak ditanyakan"). */
@Immutable
data class PathwayPlan(
    val activeSteps: List<PathwaySymptomStep>,
    val skippedCodes: Set<String>,
)

/**
 * Katalog jalur pertanyaan per keluhan (A–D), gerbang gejala, durasi & faktor risiko terfokus
 * sesuai Keputusan K13 (Rancangan Skrining Efisien Berbasis Guideline ACG/NICE/WGO/Rome IV/Alvarado/PPK FKTP).
 *
 * Data-driven: bila `kb.pathways` tersedia (KB v2 yang dikelola Ahli Pakar S9 & disetujui Admin S10),
 * urutan pertanyaan, gerbang, red flag, dan chip durasi langsung membaca dari KB tanpa update APK.
 */
object ScreeningPathwayCatalog {
    const val CAT_CHEST = "CHEST_EPIGASTRIC"
    const val CAT_DIARRHEA = "DIARRHEA"
    const val CAT_CONSTIPATION = "CONSTIPATION"
    const val CAT_ABDOMINAL = "ABDOMINAL_PAIN"

    val ALL_TRIGGER_OPTIONS: Map<String, TriggerOption> = listOf(
        TriggerOption(
            code = "E01",
            title = "Makanan berisiko / kurang higienis",
            description = "Makan makanan mentah/setengah matang, basi atau lama di suhu ruang, jajanan kurang bersih, seafood, atau susu/jus tidak dipasteurisasi.",
        ),
        TriggerOption(
            code = "E02",
            title = "Orang lain yang makan makanan sama juga sakit",
            description = "Keluarga atau teman yang menyantap makanan yang sama juga mengalami diare atau mual.",
        ),
        TriggerOption(
            code = "E03",
            title = "Minum air tidak dimasak / kurang bersih",
            description = "Mengonsumsi air mentah, es batu, atau sumber air yang kebersihannya meragukan.",
        ),
        TriggerOption(
            code = "E04",
            title = "Baru bepergian ke luar kota / luar negeri",
            description = "Riwayat perjalanan dalam beberapa hari terakhir sebelum keluhan muncul.",
        ),
        TriggerOption(
            code = "E05",
            title = "Minum antibiotik dalam 3 bulan terakhir",
            description = "Pernah atau sedang mengonsumsi obat antibiotik dalam 3 bulan terakhir.",
            timeframeNote = "Dalam 3 bulan terakhir",
        ),
        TriggerOption(
            code = "E06",
            title = "Kebiasaan makan pemicu asam lambung",
            description = "Makan <= 2-3 jam sebelum tidur, porsi besar/berlemak, pedas, kopi, cokelat, alkohol, atau merokok.",
        ),
        TriggerOption(
            code = "E07",
            title = "Telat makan atau stres berat",
            description = "Pola makan tidak teratur, sering melewatkan jam makan, atau mengalami stres berat.",
        ),
        TriggerOption(
            code = "E08",
            title = "Baru mulai obat pemicu sembelit (zat besi, kalsium, antinyeri)",
            description = "Sembelit muncul setelah mulai mengonsumsi suplemen zat besi, kalsium, antasida aluminium, atau obat baru.",
        ),
        TriggerOption(
            code = "E10",
            title = "Muncul setelah makanan pemicu alergi / 'tidak cocok'",
            description = "Keluhan muncul setelah mengonsumsi makanan tertentu (susu, seafood, kacang, telur, gandum, atau makanan lain yang tidak cocok).",
        ),
        TriggerOption(
            code = "E11",
            title = "Pernah didiagnosis alergi makanan / intoleransi laktosa",
            description = "Riwayat alergi makanan atau intoleransi laktosa yang sudah pernah dipastikan dokter.",
            timeframeNote = "Riwayat medis",
        ),
    ).associateBy { it.code }

    /** Opsi cepat E09 (jam terakhir makan/minum — tampil kondisional bila ada indikasi IGD/RLQ). */
    val LAST_MEAL_QUICK_OPTIONS: List<String> = listOf(
        "< 2 jam yang lalu",
        "2-6 jam yang lalu",
        "6-12 jam yang lalu",
        "> 12 jam yang lalu",
    )

    private fun pathwayDef(kb: KnowledgeBase?, category: String?): PathwayDefinition? =
        if (category == null) null else kb?.pathways?.firstOrNull { it.code == category }

    /** Chip durasi F01 cepat sesuai ambang triase jalur aktif (K13; data-driven dari KB v2 bila tersedia). */
    fun durationChipsFor(kb: KnowledgeBase?, category: String?): List<QuickChip> {
        pathwayDef(kb, category)?.durationChips?.takeIf { it.isNotEmpty() }?.let { return it }
        return when (category) {
            CAT_CHEST -> listOf(
                QuickChip("< 7 hari", 3),
                QuickChip("7-13 hari", 10),
                QuickChip("≥ 14 hari", 14),
            )
            CAT_DIARRHEA -> listOf(
                QuickChip("< 3 hari", 1),
                QuickChip("3-6 hari", 4),
                QuickChip("≥ 7 hari", 7),
            )
            CAT_CONSTIPATION -> listOf(
                QuickChip("< 7 hari", 3),
                QuickChip("7-20 hari", 14),
                QuickChip("≥ 21 hari", 21),
            )
            CAT_ABDOMINAL -> listOf(
                QuickChip("< 24 jam", 0),
                QuickChip("1-2 hari", 2),
                QuickChip("≥ 3 hari", 3),
            )
            else -> listOf(
                QuickChip("< 3 hari", 1),
                QuickChip("3-13 hari", 7),
                QuickChip("≥ 14 hari", 14),
            )
        }
    }

    private val ALL_RISK_ITEMS_BY_ID: Map<String, PathwayRiskItem> by lazy {
        listOf(
            riskItemsForCategory(CAT_CHEST),
            riskItemsForCategory(CAT_DIARRHEA),
            riskItemsForCategory(CAT_CONSTIPATION),
            riskItemsForCategory(CAT_ABDOMINAL),
        ).flatten().associateBy { it.id }
    }

    /**
     * Daftar ringkas faktor risiko penentu triase (F03, F04, E02, E05, E10) khusus jalur aktif (K13).
     * Bila KB server menyediakan `riskItemCodes`, susun daftar mengikuti konfigurasi Pakar tersebut.
     */
    fun riskItemsForCategory(
        category: String?,
        excludeIds: Set<String> = emptySet(),
        kb: KnowledgeBase? = null,
    ): List<PathwayRiskItem> {
        val kbRiskCodes = pathwayDef(kb, category)?.riskItemCodes?.takeIf { it.isNotEmpty() }
        if (kbRiskCodes != null) {
            val fromKb = kbRiskCodes.mapNotNull { ALL_RISK_ITEMS_BY_ID[it] }
            if (fromKb.isNotEmpty()) return fromKb.filter { it.id !in excludeIds }
        }
        val items = when (category) {
            CAT_CHEST -> listOf(
                PathwayRiskItem(
                    id = "F03_UPPER",
                    bucket = RiskBucket.ALARM_F03,
                    title = "Sulit/nyeri menelan, berat badan turun tanpa sebab, atau muntah berulang",
                    description = "Tanda waspada saluran cerna atas yang memerlukan evaluasi dokter (NICE/ACG).",
                ),
                PathwayRiskItem(
                    id = "F04_NSAID",
                    bucket = RiskBucket.DRUG_RISK_F04,
                    title = "Rutin minum obat antinyeri (NSAID) atau nyeri ulu hati tembus ke punggung",
                    description = "Ibuprofen, asam mefenamat, diklofenak, aspirin rutin meningkatkan risiko iritasi/tukak lambung.",
                ),
                PathwayRiskItem(
                    id = "E10",
                    bucket = RiskBucket.TRIGGER_E,
                    title = "Keluhan muncul setelah makanan pemicu alergi / 'tidak cocok'",
                    description = "Misalnya susu, seafood, kacang, telur, gandum, atau makanan tertentu.",
                    triggerCode = "E10",
                ),
            )
            CAT_DIARRHEA -> listOf(
                PathwayRiskItem(
                    id = "E05",
                    bucket = RiskBucket.TRIGGER_E,
                    title = "Minum antibiotik dalam 3 bulan terakhir",
                    description = "Diare pasca-antibiotik berisiko infeksi khusus (C. difficile) dan perlu diperiksa dokter.",
                    triggerCode = "E05",
                ),
                PathwayRiskItem(
                    id = "E02",
                    bucket = RiskBucket.TRIGGER_E,
                    title = "Orang lain yang makan makanan sama juga mengalami diare/mual",
                    description = "Mengarah pada dugaan keracunan makanan bersama yang perlu evaluasi medis.",
                    triggerCode = "E02",
                ),
                PathwayRiskItem(
                    id = "F03_DIARRHEA",
                    bucket = RiskBucket.ALARM_F03,
                    title = "Muntah terus-menerus atau berat badan turun tanpa sebab jelas",
                    description = "Mempersulit penggantian cairan dan memerlukan pemeriksaan dokter.",
                ),
                PathwayRiskItem(
                    id = "E10",
                    bucket = RiskBucket.TRIGGER_E,
                    title = "Muncul setelah makanan pemicu alergi / 'tidak cocok'",
                    description = "Misalnya susu/laktosa, seafood, atau makanan lain yang tidak cocok.",
                    triggerCode = "E10",
                ),
            )
            CAT_CONSTIPATION -> listOf(
                PathwayRiskItem(
                    id = "F03_CONSTIPATION_CHANGE",
                    bucket = RiskBucket.ALARM_F03,
                    title = "Perubahan pola BAB mendadak (terutama usia ≥ 50 thn) atau berat badan turun",
                    description = "Tanda waspada kolorektal yang perlu diperiksa dokter (ACG/AGA).",
                ),
                PathwayRiskItem(
                    id = "F03_CONSTIPATION_PALLOR",
                    bucket = RiskBucket.ALARM_F03,
                    title = "Sangat pucat/lemas ekstrem atau muntah berulang",
                    description = "Perlu evaluasi medis untuk menyingkirkan anemia atau gangguan saluran cerna.",
                ),
                PathwayRiskItem(
                    id = "E08",
                    bucket = RiskBucket.TRIGGER_E,
                    title = "Muncul setelah mulai obat/suplemen baru (zat besi, kalsium, antinyeri)",
                    description = "Dicatat untuk bahan konsultasi dokter atau apoteker.",
                    triggerCode = "E08",
                ),
            )
            CAT_ABDOMINAL -> listOf(
                PathwayRiskItem(
                    id = "F03_ABDOMEN",
                    bucket = RiskBucket.ALARM_F03,
                    title = "Berat badan turun tanpa sebab, muntah berulang, atau sangat pucat/lemas",
                    description = "Tanda waspada yang memerlukan evaluasi dokter lebih lanjut.",
                ),
                PathwayRiskItem(
                    id = "F04_NSAID",
                    bucket = RiskBucket.DRUG_RISK_F04,
                    title = "Rutin minum obat antinyeri (NSAID seperti ibuprofen/asam mefenamat/aspirin)",
                    description = "Meningkatkan risiko tukak lambung atau perdarahan saluran cerna.",
                ),
                PathwayRiskItem(
                    id = "E10",
                    bucket = RiskBucket.TRIGGER_E,
                    title = "Muncul setelah makanan pemicu alergi / 'tidak cocok'",
                    description = "Keluhan muncul tidak lama setelah menyantap makanan tertentu.",
                    triggerCode = "E10",
                ),
            )
            else -> listOf(
                PathwayRiskItem(
                    id = "F03_GENERAL",
                    bucket = RiskBucket.ALARM_F03,
                    title = "Sulit menelan, berat badan turun tanpa sebab, atau muntah berulang",
                    description = "Tanda waspada yang perlu diperiksa dokter.",
                ),
                PathwayRiskItem(
                    id = "E10",
                    bucket = RiskBucket.TRIGGER_E,
                    title = "Muncul setelah makanan pemicu alergi / 'tidak cocok'",
                    description = "Keluhan muncul setelah mengonsumsi makanan tertentu.",
                    triggerCode = "E10",
                ),
            )
        }
        return items.filter { it.id !in excludeIds }
    }

    /** Kompatibilitas API lama (digunakan untuk daftar pemicu jalur). */
    fun triggersForCategory(category: String, excludeCodes: Set<String> = emptySet()): List<TriggerOption> {
        val codes = when (category) {
            CAT_CHEST -> listOf("E10")
            CAT_DIARRHEA -> listOf("E05", "E02", "E10")
            CAT_CONSTIPATION -> listOf("E08")
            CAT_ABDOMINAL -> listOf("E10")
            else -> listOf("E10")
        }
        return codes.filter { it !in excludeCodes }.mapNotNull { ALL_TRIGGER_OPTIONS[it] }
    }

    /** K13: Hanya Jalur D (Nyeri Perut) yang memiliki layar pembuka (Peta Lokasi Nyeri Interaktif). */
    fun hasOpenerStepFor(category: String): Boolean = category == CAT_ABDOMINAL

    /**
     * Urutan pemeriksaan Red Flag (G17–G21 + G22 jika perempuan 12–50 + G23) disesuaikan jalur keluhan utama.
     * Daftar red flag TIDAK PERNAH dikurangi; hanya urutannya yang memprioritaskan bahaya paling dekat dengan keluhan.
     */
    fun redFlagOrderFor(primaryCategory: String?, kb: KnowledgeBase? = null): List<String> {
        pathwayDef(kb, primaryCategory)?.redFlagPriorityOrder?.takeIf { it.isNotEmpty() }?.let { kbOrder ->
            val defaults = defaultRedFlagOrderFor(primaryCategory)
            return (kbOrder + defaults).distinct()
        }
        return defaultRedFlagOrderFor(primaryCategory)
    }

    private fun defaultRedFlagOrderFor(primaryCategory: String?): List<String> = when (primaryCategory) {
        CAT_CHEST -> listOf("G21", "G17", "G18", "G19", "G20", "G23", "G22")
        CAT_DIARRHEA -> listOf("G19", "G18", "G17", "G20", "G21", "G23", "G22")
        CAT_CONSTIPATION -> listOf("G20", "G18", "G17", "G19", "G21", "G23", "G22")
        CAT_ABDOMINAL -> listOf("G20", "G22", "G17", "G18", "G19", "G21", "G23")
        else -> listOf("G17", "G18", "G19", "G20", "G21", "G23", "G22")
    }

    /**
     * Membangun rencana pertanyaan gejala per jalur dengan GERBANG deterministik (K13):
     * - Bila `kb.pathways` tersedia (KB v2 dari Ahli Pakar & Admin), aturan `steps` + `showIf` diikuti 100% data-driven.
     * - Bila KB masih v1, memakai 12 gejala inti K13 (3–5 layar per jalur, tanpa duplikasi, silang keselamatan G16 selalu terjaga).
     */
    fun buildPathwayPlan(
        kb: KnowledgeBase,
        category: String,
        answers: Map<String, SymptomAnswer>,
        @Suppress("UNUSED_PARAMETER") chestOpener: ChestOpenerChoice? = null,
        painLocation: PainLocationOption? = null,
        excludeCodes: Set<String> = emptySet(),
    ): PathwayPlan {
        val byCode = kb.symptoms.associateBy { it.code }
        val kbPathway = pathwayDef(kb, category)
        if (kbPathway?.steps != null && kbPathway.steps.isNotEmpty()) {
            return buildFromKbPathway(kbPathway, byCode, category, answers, painLocation, excludeCodes)
        }

        val activeCodes = LinkedHashSet<String>()
        val skipped = LinkedHashSet<String>()

        fun addIfEligible(code: String) {
            if (code !in excludeCodes && code in byCode) {
                activeCodes.add(code)
            }
        }

        fun markSkipped(vararg codes: String) {
            for (c in codes) {
                if (c !in excludeCodes && c !in answers && c !in activeCodes) {
                    skipped.add(c)
                }
            }
        }

        fun isAnsweredNegative(code: String): Boolean {
            val ans = answers[code] ?: return false
            return !ans.asBoolean
        }

        fun isAnsweredPositive(code: String): Boolean = answers[code]?.asBoolean == true

        fun appendCrossAppendicitis() {
            addIfEligible("G16")
            if (isAnsweredPositive("G16")) {
                addIfEligible("G15")
            } else if (isAnsweredNegative("G16")) {
                markSkipped("G15")
            }
        }

        when (category) {
            CAT_CHEST -> {
                // K13 Jalur A (3–5 layar): G01 → (gerbang) G02 → G05 → G06 (mual/begah/cepat kenyang) → G16 (silang) → (gerbang) G15
                addIfEligible("G01")
                if (isAnsweredNegative("G01")) {
                    markSkipped("G02")
                } else {
                    addIfEligible("G02")
                }
                addIfEligible("G05")
                addIfEligible("G06")
                appendCrossAppendicitis()
            }

            CAT_DIARRHEA -> {
                // K13 Jalur B (3–4 layar): G09 → G11 (demam) → (gerbang) G10 (kram/mulas/mual) → G16 (silang) → (gerbang) G15
                addIfEligible("G09")
                addIfEligible("G11")
                if (isAnsweredNegative("G09")) {
                    markSkipped("G10")
                } else {
                    addIfEligible("G10")
                }
                appendCrossAppendicitis()
            }

            CAT_CONSTIPATION -> {
                // K13 Jalur C (2–3 layar): G13 (Bristol) → G12 (frekuensi) → (gerbang) G14 (mengejan/tidak tuntas/begah)
                addIfEligible("G13")
                addIfEligible("G12")
                if (isAnsweredNegative("G13") && isAnsweredNegative("G12")) {
                    markSkipped("G14")
                } else {
                    addIfEligible("G14")
                }
            }

            CAT_ABDOMINAL -> {
                // K13 Jalur D (4–5 layar): G16 (tak pernah dilewati) → (gerbang) G15 → G11 → G06 (mual/hilang nafsu makan) → (kondisional) G01 bila ulu hati & ¬G16
                addIfEligible("G16")
                val highAppendixSuspicion = isAnsweredPositive("G16") ||
                    painLocation == PainLocationOption.RLQ ||
                    painLocation == PainLocationOption.UMBILICAL
                if (highAppendixSuspicion) {
                    addIfEligible("G15")
                } else if (isAnsweredNegative("G16")) {
                    markSkipped("G15")
                }
                addIfEligible("G11")
                addIfEligible("G06")
                if (painLocation == PainLocationOption.EPIGASTRIC && !isAnsweredPositive("G16")) {
                    addIfEligible("G05")
                    addIfEligible("G01")
                }
            }
        }

        val steps = activeCodes.mapNotNull { code ->
            val info = byCode[code] ?: return@mapNotNull null
            PathwaySymptomStep(
                symptom = info,
                displayQuestion = localizedQuestionFor(code, category, info),
            )
        }
        return PathwayPlan(activeSteps = steps, skippedCodes = skipped)
    }

    private fun buildFromKbPathway(
        pathway: PathwayDefinition,
        byCode: Map<String, SymptomInfo>,
        category: String,
        answers: Map<String, SymptomAnswer>,
        painLocation: PainLocationOption?,
        excludeCodes: Set<String>,
    ): PathwayPlan {
        val activeCodes = LinkedHashSet<String>()
        val skipped = LinkedHashSet<String>()

        for (step in pathway.steps.orEmpty()) {
            val code = step.symptomCode
            if (code in excludeCodes || code !in byCode) continue
            val gate = step.showIf
            if (gate == null) {
                activeCodes.add(code)
                continue
            }

            val reqLocations = gate.painLocations?.filter { it.isNotBlank() }?.map { it.uppercase() }?.toSet()
            val locationMatches = reqLocations.isNullOrEmpty() || (painLocation != null && painLocation.code in reqLocations)
            val gateSymCode = gate.symptomCode?.takeIf { it.isNotBlank() }
            val whenNegative = gate.whenNegative == true

            val shouldShow = when {
                gateSymCode == null -> locationMatches
                whenNegative -> {
                    // Syarat negatif + lokasi nyeri (contoh: G05/G01 di Jalur Nyeri Perut hanya untuk Ulu Hati dan G16 negatif)
                    val ans = answers[gateSymCode]
                    val symNotPositive = ans == null || ans.cfUser < gate.minCf
                    locationMatches && symNotPositive
                }
                else -> {
                    val ans = answers[gateSymCode]
                    if (!reqLocations.isNullOrEmpty() && locationMatches) {
                        // Untuk G15 di Jalur Nyeri Perut: tampil bila lokasi RLQ/UMBILICAL atau gejala pemicu positif
                        true
                    } else if (ans == null) {
                        gateSymCode != "G16" && reqLocations.isNullOrEmpty()
                    } else {
                        ans.cfUser >= gate.minCf
                    }
                }
            }

            if (shouldShow) {
                activeCodes.add(code)
            } else if (code !in answers) {
                skipped.add(code)
            }
        }

        val steps = activeCodes.mapNotNull { code ->
            val info = byCode[code] ?: return@mapNotNull null
            PathwaySymptomStep(
                symptom = info,
                displayQuestion = localizedQuestionFor(code, category, info),
            )
        }
        return PathwayPlan(activeSteps = steps, skippedCodes = skipped)
    }

    /** Kalimat pertanyaan kontekstual & ringkas sesuai jalur keluhan utama (K13; memprioritaskan `questionsByPathway` dari KB v2). */
    fun localizedQuestionFor(code: String, category: String, info: SymptomInfo): String {
        info.questionsByPathway?.get(category)?.takeIf { it.isNotBlank() }?.let { return it }
        return localizedQuestionFor(code, category, info.question)
    }

    /** Overload kompatibilitas kalimat pertanyaan kontekstual per jalur (K13). */
    fun localizedQuestionFor(code: String, category: String, fallback: String): String = when (code) {
        "G02" -> "Apakah terasa cairan asam/pahit naik ke tenggorokan atau mulut, atau keluhan memburuk saat berbaring dan setelah makan?"
        "G06" -> when (category) {
            CAT_CHEST -> "Apakah keluhan di dada/ulu hati disertai mual, perut kembung/begah, atau cepat kenyang saat makan?"
            CAT_DIARRHEA -> "Apakah diarenya disertai rasa mual atau ingin muntah?"
            CAT_ABDOMINAL -> "Apakah nyeri perutnya disertai mual, muntah ringan, atau nafsu makan hilang drastis?"
            else -> fallback
        }
        "G10" -> when (category) {
            CAT_DIARRHEA -> "Apakah diarenya disertai perut kram/mulas melilit atau rasa mual?"
            else -> fallback
        }
        "G14" -> "Apakah Anda harus mengejan kuat, merasa BAB tidak tuntas, atau perut terasa penuh/begah?"
        "G16" -> when (category) {
            CAT_CHEST -> "Sebagai pemeriksaan keselamatan, apakah Anda juga merasakan nyeri di perut kanan bawah yang makin tajam saat berjalan, batuk, atau ditekan?"
            CAT_DIARRHEA -> "Selain diare, apakah ada nyeri di perut kanan bawah yang makin tajam saat berjalan, batuk, atau ditekan?"
            else -> fallback
        }
        "G11" -> when (category) {
            CAT_DIARRHEA -> "Apakah diarenya disertai demam (suhu tubuh ≥ 37,5 °C atau badan terasa panas/menggigil)?"
            CAT_ABDOMINAL -> "Apakah nyeri perutnya disertai demam (suhu tubuh ≥ 37,5 °C atau badan terasa panas/menggigil)?"
            else -> fallback
        }
        "G01" -> when (category) {
            CAT_ABDOMINAL -> "Apakah nyeri ulu hati Anda juga disertai rasa panas/terbakar naik ke dada (heartburn)?"
            else -> fallback
        }
        else -> fallback
    }

    /**
     * Saran edukasi non-farmakologis tambahan berdasarkan faktor pemicu yang dicentang (PRD Tabel 4.11).
     * Ditampilkan paling atas di tab edukasi S6.
     */
    fun triggerEducationTips(triggers: Set<String>): List<String> {
        val tips = LinkedHashSet<String>()
        if ("E01" in triggers || "E03" in triggers) {
            tips.add("Masak makanan hingga matang sempurna, hindari makanan basi atau terlalu lama di suhu ruang, minum air matang/kemasan, dan cuci tangan dengan sabun sebelum makan.")
        }
        if ("E02" in triggers) {
            tips.add("Beri tahu orang lain yang menyantap makanan yang sama untuk ikut memantau gejala; laporkan ke puskesmas bila banyak yang mengalami keluhan serupa.")
        }
        if ("E04" in triggers) {
            tips.add("Sampaikan riwayat perjalanan luar kota/luar negeri Anda kepada dokter saat pemeriksaan.")
        }
        if ("E05" in triggers) {
            tips.add("Sampaikan riwayat konsumsi antibiotik dalam 3 bulan terakhir kepada dokter; jangan menghentikan atau memulai obat sendiri tanpa arahan dokter.")
        }
        if ("E06" in triggers) {
            tips.add("Beri jeda 2-3 jam antara waktu makan dan tidur, makan dalam porsi kecil, serta kurangi makanan berlemak/pedas, kopi, cokelat, alkohol, dan rokok.")
        }
        if ("E07" in triggers) {
            tips.add("Biasakan makan secara teratur pada jam yang konsisten dan kelola stres dengan istirahat yang cukup.")
        }
        if ("E08" in triggers) {
            tips.add("Tingkatkan asupan serat 25-30 g/hari, minum air cukup, aktif bergerak, jangan menahan BAB, serta tanyakan ke dokter atau apoteker bila sembelit muncul setelah obat/suplemen baru.")
        }
        if ("E10" in triggers || "E11" in triggers) {
            tips.add("Catat makanan yang dicurigai memicu keluhan dan hindari sementara, selalu baca label kemasan, serta pastikan ke dokter bila reaksi baru terjadi pertama kali.")
        }
        return tips.toList()
    }
}
