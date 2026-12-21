package com.example.healio.domain.engine

import androidx.compose.runtime.Immutable
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.domain.model.SymptomInfo

/** Pilihan pertanyaan pembuka Jalur A (Dada / Ulu Hati) — hanya pengarah urutan G01 vs G05. */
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

/** Opsi faktor pemicu (E01–E11) sesuai Keputusan K10 & PRD Screna Revisi 3. */
@Immutable
data class TriggerOption(
    val code: String,
    val title: String,
    val description: String,
    val timeframeNote: String = "Dalam 3 hari terakhir",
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
 * Katalog jalur pertanyaan per keluhan (A–D), gerbang gejala, faktor pemicu E01–E11,
 * dan edukasi personalisasi pemicu sesuai Keputusan K10 & PRD Screna Revisi 3.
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
            description = "Makan ≤ 2–3 jam sebelum tidur, porsi besar/berlemak, pedas, kopi, cokelat, alkohol, atau merokok.",
        ),
        TriggerOption(
            code = "E07",
            title = "Telat makan atau stres berat",
            description = "Pola makan tidak teratur, sering melewatkan jam makan, atau mengalami stres berat.",
        ),
        TriggerOption(
            code = "E08",
            title = "Pola makan/aktivitas pemicu sembelit",
            description = "Kurang sayur/buah, kurang minum, jarang bergerak/duduk lama, sering menahan BAB, perubahan rutinitas/perjalanan, atau obat baru (zat besi, kalsium, antasida).",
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

    /** Opsi cepat E09 (jam terakhir makan/minum — khusus Jalur D, hanya untuk ringkasan IGD). */
    val LAST_MEAL_QUICK_OPTIONS: List<String> = listOf(
        "< 2 jam yang lalu",
        "2–6 jam yang lalu",
        "6–12 jam yang lalu",
        "> 12 jam yang lalu",
    )

    /** Daftar pemicu yang ditampilkan di layar Pemicu untuk tiap jalur keluhan (tidak termasuk E11 yg ada di Kondisi Anda). */
    fun triggersForCategory(category: String, excludeCodes: Set<String> = emptySet()): List<TriggerOption> {
        val codes = when (category) {
            CAT_CHEST -> listOf("E06", "E07", "E10")
            CAT_DIARRHEA -> listOf("E01", "E02", "E03", "E04", "E05", "E10")
            CAT_CONSTIPATION -> listOf("E08", "E10")
            CAT_ABDOMINAL -> listOf("E10")
            else -> listOf("E10")
        }
        return codes.filter { it !in excludeCodes }.mapNotNull { ALL_TRIGGER_OPTIONS[it] }
    }

    /** Apakah jalur membutuhkan layar Pemicu (termasuk input E09 jam terakhir makan pada Jalur D). */
    fun hasTriggerStepFor(category: String, alreadyAskedTriggers: Set<String>, hasAskedLastMeal: Boolean): Boolean {
        val hasChecklist = triggersForCategory(category, alreadyAskedTriggers).isNotEmpty()
        val needsLastMeal = category == CAT_ABDOMINAL && !hasAskedLastMeal
        return hasChecklist || needsLastMeal
    }

    /** Apakah jalur memiliki layar pembuka pengarah (Jalur A: rasa dada/ulu hati; Jalur D: lokasi nyeri). */
    fun hasOpenerStepFor(category: String): Boolean =
        category == CAT_CHEST || category == CAT_ABDOMINAL

    /**
     * Urutan pemeriksaan Red Flag (G17–G21 + G22 jika perempuan 12–50 + G23) disesuaikan jalur keluhan utama (K10).
     * Daftar red flag TIDAK PERNAH dikurangi; hanya urutannya yang memprioritaskan bahaya paling dekat dengan keluhan.
     */
    fun redFlagOrderFor(primaryCategory: String?): List<String> = when (primaryCategory) {
        CAT_CHEST -> listOf("G21", "G17", "G18", "G19", "G20", "G22", "G23")
        CAT_DIARRHEA -> listOf("G19", "G18", "G17", "G20", "G21", "G22", "G23")
        CAT_CONSTIPATION -> listOf("G20", "G18", "G17", "G19", "G21", "G22", "G23")
        CAT_ABDOMINAL -> listOf("G20", "G22", "G17", "G18", "G19", "G21", "G23")
        else -> listOf("G17", "G18", "G19", "G20", "G21", "G22", "G23")
    }

    /**
     * Membangun rencana pertanyaan gejala per jalur dengan GERBANG deterministik (K10):
     * - Gerbang hanya melewati gejala turunan yang tidak dapat mengaktifkan aturan tanpa gejala kunci.
     * - Pertanyaan silang keselamatan G16 (+G15 bila Ya) selalu hadir di jalur A, B, dan D.
     * - Pertanyaan yang sudah dijawab di jalur pertama (`excludeCodes`) tidak pernah ditanyakan ulang.
     */
    fun buildPathwayPlan(
        kb: KnowledgeBase,
        category: String,
        answers: Map<String, SymptomAnswer>,
        chestOpener: ChestOpenerChoice? = null,
        painLocation: PainLocationOption? = null,
        excludeCodes: Set<String> = emptySet(),
    ): PathwayPlan {
        val byCode = kb.symptoms.associateBy { it.code }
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

        fun appendGerdGroup() {
            addIfEligible("G01")
            if (isAnsweredNegative("G01")) {
                markSkipped("G02", "G03", "G04")
            } else {
                addIfEligible("G02")
                addIfEligible("G03")
                addIfEligible("G04")
            }
        }

        fun appendGastritisGroup(includeG06: Boolean = true) {
            addIfEligible("G05")
            if (includeG06) addIfEligible("G06") // G06 tetap ditanyakan walau G05 tidak ada (TC30)
            if (isAnsweredNegative("G05")) {
                markSkipped("G07", "G08")
            } else {
                addIfEligible("G07")
                addIfEligible("G08")
            }
        }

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
                if (chestOpener == ChestOpenerChoice.EPIGASTRIC) {
                    appendGastritisGroup()
                    appendGerdGroup()
                } else {
                    appendGerdGroup()
                    appendGastritisGroup()
                }
                appendCrossAppendicitis()
            }

            CAT_DIARRHEA -> {
                addIfEligible("G09")
                if (isAnsweredNegative("G09")) {
                    markSkipped("G10")
                } else {
                    addIfEligible("G10")
                }
                addIfEligible("G06")
                addIfEligible("G11")
                appendCrossAppendicitis()
            }

            CAT_CONSTIPATION -> {
                addIfEligible("G13")
                if (isAnsweredNegative("G13")) {
                    markSkipped("G12", "G14", "G07")
                } else {
                    addIfEligible("G12")
                    addIfEligible("G14")
                    addIfEligible("G07")
                }
            }

            CAT_ABDOMINAL -> {
                // Lokasi nyeri TIDAK PERNAH melewati G16 (K10)
                appendCrossAppendicitis()
                addIfEligible("G11")
                addIfEligible("G06")
                addIfEligible("G08")
                if (painLocation == PainLocationOption.EPIGASTRIC) {
                    // Bila lokasi nyeri di ulu hati, pertanyaan inti jalur A ikut ditanyakan tanpa mengulang G06/G08
                    addIfEligible("G05")
                    if (isAnsweredNegative("G05")) {
                        markSkipped("G07")
                    } else {
                        addIfEligible("G07")
                    }
                    appendGerdGroup()
                }
            }
        }

        val steps = activeCodes.mapNotNull { code ->
            val info = byCode[code] ?: return@mapNotNull null
            PathwaySymptomStep(
                symptom = info,
                displayQuestion = localizedQuestionFor(code, category, info.question),
            )
        }
        return PathwayPlan(activeSteps = steps, skippedCodes = skipped)
    }

    /** Kalimat pertanyaan kontekstual sesuai jalur keluhan utama (K10). */
    fun localizedQuestionFor(code: String, category: String, fallback: String): String = when (code) {
        "G06" -> when (category) {
            CAT_CHEST -> "Apakah keluhan di dada/ulu hati Anda disertai rasa mual atau ingin muntah?"
            CAT_DIARRHEA -> "Apakah diarenya disertai rasa mual atau ingin muntah?"
            CAT_ABDOMINAL -> "Apakah nyeri perutnya disertai rasa mual atau ingin muntah?"
            else -> fallback
        }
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
        else -> fallback
    }

    /**
     * Saran edukasi non-farmakologis tambahan berdasarkan pemicu yang dicentang (PRD Tabel 4.11).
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
            tips.add("Beri jeda 2–3 jam antara waktu makan dan tidur, makan dalam porsi kecil, serta kurangi makanan berlemak/pedas, kopi, cokelat, alkohol, dan rokok.")
        }
        if ("E07" in triggers) {
            tips.add("Biasakan makan secara teratur pada jam yang konsisten dan kelola stres dengan istirahat yang cukup.")
        }
        if ("E08" in triggers) {
            tips.add("Tingkatkan asupan serat 25–30 g/hari, minum air cukup, aktif bergerak, jangan menahan BAB, serta tanyakan ke dokter atau apoteker bila sembelit muncul setelah obat baru.")
        }
        if ("E10" in triggers || "E11" in triggers) {
            tips.add("Catat makanan yang dicurigai memicu keluhan dan hindari sementara, selalu baca label kemasan, serta pastikan ke dokter bila reaksi baru terjadi pertama kali.")
        }
        return tips.toList()
    }
}
