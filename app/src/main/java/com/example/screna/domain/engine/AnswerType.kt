package com.example.screna.domain.engine

import androidx.compose.runtime.Immutable
import com.example.screna.domain.model.SymptomInfo

/**
 * Opsi jawaban terstruktur dengan konversi langsung ke CF_user (0.0–1.0) sesuai K5 & PRD Screna.
 */
@Immutable
data class AnswerOption(
    val id: String,
    val label: String,
    val subtitle: String? = null,
    val cfUser: Double,
    val isHighFever: Boolean = false,
) {
    /** Untuk aturan deterministik (red flag & triase), gejala dianggap aktif bila CF_user >= 0,2. */
    val asBoolean: Boolean get() = cfUser >= CertaintyFactor.THRESHOLD
}

/**
 * Jawaban mentah yang direkam per gejala untuk ditampilkan pada bagian "Jawaban Anda" (K7)
 * dan disimpan pada draf Room.
 */
@Immutable
data class SymptomAnswer(
    val optionId: String,
    val rawLabel: String,
    val cfUser: Double,
    val isHighFever: Boolean = false,
) {
    val asBoolean: Boolean get() = cfUser >= CertaintyFactor.THRESHOLD
}

/**
 * Tipe jawaban per gejala sesuai Keputusan K5 (PRD Sistem Pakar):
 * - Ya/Tidak: red flag & tanda pasti (G02–G04, G14–G22)
 * - Frekuensi: G01 (Montreal), G09 (WHO), G12 (Rome IV)
 * - Intensitas 3 tingkat: G05–G08, G10 (Rome IV / CTCAE v5.0)
 * - Suhu: G11
 * - Grid Bristol Stool Chart: G13 (tipe 1–7)
 */
@Immutable
sealed interface AnswerType {
    val options: List<AnswerOption>

    @Immutable
    data class YesNo(
        override val options: List<AnswerOption> = DEFAULT_YES_NO,
    ) : AnswerType

    @Immutable
    data class Frequency(
        val promptHint: String,
        override val options: List<AnswerOption>,
    ) : AnswerType

    @Immutable
    data class Intensity3Level(
        override val options: List<AnswerOption>,
    ) : AnswerType

    @Immutable
    data class Temperature(
        override val options: List<AnswerOption> = DEFAULT_TEMPERATURE,
    ) : AnswerType

    @Immutable
    data class BristolStool(
        override val options: List<AnswerOption> = BRISTOL_TYPES,
    ) : AnswerType

    companion object {
        val DEFAULT_YES_NO = listOf(
            AnswerOption("yes", "Ya", cfUser = 1.0),
            AnswerOption("no", "Tidak", cfUser = 0.0),
        )

        val DEFAULT_TEMPERATURE = listOf(
            AnswerOption("normal", "Tidak demam (< 37,5 °C)", cfUser = 0.0),
            AnswerOption("felt_hot", "Badan terasa panas", "Belum diukur dengan termometer", cfUser = 1.0),
            AnswerOption("fever_mid", "37,5 - 38,4 °C", "Demam ringan-sedang", cfUser = 1.0),
            AnswerOption("fever_high", "≥ 38,5 °C", "Demam tinggi", cfUser = 1.0, isHighFever = true),
        )

        val BRISTOL_TYPES = listOf(
            AnswerOption("bristol_1", "Tipe 1", "Butiran keras terpisah seperti kacang (sulit keluar)", cfUser = 1.0),
            AnswerOption("bristol_2", "Tipe 2", "Berbentuk sosis tetapi menggumpal & keras", cfUser = 1.0),
            AnswerOption("bristol_3", "Tipe 3", "Seperti sosis dengan retakan di permukaan (normal)", cfUser = 0.0),
            AnswerOption("bristol_4", "Tipe 4", "Halus, lunak, seperti sosis/ular (normal ideal)", cfUser = 0.0),
            AnswerOption("bristol_5", "Tipe 5", "Potongan lunak bertepi jelas (mudah keluar)", cfUser = 0.0),
            AnswerOption("bristol_6", "Tipe 6", "Lembek/bubur dengan tepi tidak beraturan", cfUser = 0.0),
            AnswerOption("bristol_7", "Tipe 7", "Cair sepenuhnya tanpa bagian padat", cfUser = 0.0),
        )
    }
}

/**
 * Pemetaan O(1) kode gejala → [AnswerType] sesuai tabel K5 di PRD Screna.
 */
object AnswerTypeCatalog {
    private val map: Map<String, AnswerType> = mapOf(
        "G01" to AnswerType.Frequency(
            promptHint = "Berapa hari dalam 7 hari terakhir Anda merasakan panas/terbakar di dada?",
            options = listOf(
                AnswerOption("g01_0", "Tidak ada (0 hari)", cfUser = 0.0),
                AnswerOption("g01_1", "1 hari dalam seminggu", "Ringan / sesekali", cfUser = 0.6),
                AnswerOption("g01_2_plus", "2 hari atau lebih dalam seminggu", "Sering (ambang Montreal GERD)", cfUser = 1.0),
            ),
        ),
        "G05" to AnswerType.Intensity3Level(
            listOf(
                AnswerOption("g05_0", "Tidak ada", cfUser = 0.0),
                AnswerOption("g05_1", "Ada, tidak mengganggu aktivitas", "Nyeri ringan / masih bisa beraktivitas", cfUser = 0.6),
                AnswerOption("g05_2", "Mengganggu aktivitas", "Nyeri perih terasa jelas atau mengganggu tidur/kerja", cfUser = 1.0),
            )
        ),
        "G06" to AnswerType.Intensity3Level(
            listOf(
                AnswerOption("g06_0", "Tidak ada", cfUser = 0.0),
                AnswerOption("g06_1", "Ringan", "Masih bisa makan dan minum seperti biasa", cfUser = 0.6),
                AnswerOption("g06_2", "Berat / mengganggu", "Asupan makan/minum berkurang signifikan atau sangat tidak nyaman", cfUser = 1.0),
            )
        ),
        "G07" to AnswerType.Intensity3Level(
            listOf(
                AnswerOption("g07_0", "Tidak ada", cfUser = 0.0),
                AnswerOption("g07_1", "Ada, tidak mengganggu", "Sedikit kembung/begah", cfUser = 0.6),
                AnswerOption("g07_2", "Mengganggu aktivitas", "Begah/cepat kenyang yang sangat mengganggu", cfUser = 1.0),
            )
        ),
        "G08" to AnswerType.Intensity3Level(
            listOf(
                AnswerOption("g08_0", "Normal", cfUser = 0.0),
                AnswerOption("g08_1", "Sedikit menurun", "Masih bisa makan meski porsi berkurang", cfUser = 0.6),
                AnswerOption("g08_2", "Sangat menurun", "Hampir tidak ada selera makan", cfUser = 1.0),
            )
        ),
        "G09" to AnswerType.Frequency(
            promptHint = "Berapa kali BAB cair/lembek (Bristol tipe 6-7) dalam 24 jam terakhir?",
            options = listOf(
                AnswerOption("g09_0_2", "0-2 kali dalam 24 jam", "Di bawah ambang diare WHO", cfUser = 0.0),
                AnswerOption("g09_3_5", "3-5 kali dalam 24 jam", "Memenuhi kriteria diare akut", cfUser = 1.0),
                AnswerOption("g09_6", "≥ 6 kali dalam 24 jam", "Diare sering", cfUser = 1.0),
            ),
        ),
        "G10" to AnswerType.Intensity3Level(
            listOf(
                AnswerOption("g10_0", "Tidak ada", cfUser = 0.0),
                AnswerOption("g10_1", "Ada, tidak mengganggu", "Mulas ringan hilang timbul", cfUser = 0.6),
                AnswerOption("g10_2", "Mengganggu aktivitas", "Kram/mulas terasa kuat", cfUser = 1.0),
            )
        ),
        "G11" to AnswerType.Temperature(),
        "G12" to AnswerType.Frequency(
            promptHint = "Berapa kali Anda buang air besar dalam 7 hari terakhir?",
            options = listOf(
                AnswerOption("g12_lt3", "Kurang dari 3 kali (< 3/minggu)", "Jarang BAB (kriteria Rome IV)", cfUser = 1.0),
                AnswerOption("g12_3_6", "3-6 kali seminggu", "Frekuensi normal", cfUser = 0.0),
                AnswerOption("g12_ge7", "≥ 7 kali seminggu", "Setiap hari / normal", cfUser = 0.0),
            ),
        ),
        "G13" to AnswerType.BristolStool(),
    )

    private val defaultYesNo = AnswerType.YesNo()

    /** Lookup O(1) tipe jawaban untuk kode gejala. Red flag (G17–G23) selalu Ya/Tidak biner. */
    fun forSymptom(code: String): AnswerType = map[code] ?: defaultYesNo

    /**
     * Resolusi tipe jawaban data-driven (K13): memakai definisi `answerType` & `options` dari KB v2
     * (yang dikelola Ahli Pakar & disetujui Admin) bila tersedia, dengan fallback ke katalog lokal.
     */
    fun forSymptom(symptom: SymptomInfo?): AnswerType {
        if (symptom == null) return defaultYesNo
        if (symptom.isRedFlag) return defaultYesNo
        val kbOpts = symptom.options?.takeIf { it.isNotEmpty() }?.map { def ->
            AnswerOption(
                id = def.id,
                label = def.label,
                subtitle = def.subtitle,
                cfUser = def.cfUser.coerceIn(0.0, 1.0),
                isHighFever = def.isHighFever == true,
            )
        }
        if (kbOpts != null) {
            return when (symptom.answerType?.uppercase()) {
                "FREQUENCY" -> AnswerType.Frequency(
                    promptHint = symptom.promptHint ?: symptom.question,
                    options = kbOpts,
                )
                "INTENSITY_3", "INTENSITY" -> AnswerType.Intensity3Level(kbOpts)
                "TEMPERATURE" -> AnswerType.Temperature(kbOpts)
                "BRISTOL" -> AnswerType.BristolStool(kbOpts)
                else -> AnswerType.YesNo(kbOpts)
            }
        }
        return forSymptom(symptom.code)
    }
}
