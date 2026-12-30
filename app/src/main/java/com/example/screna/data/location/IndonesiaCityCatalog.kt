package com.example.screna.data.location

import androidx.compose.runtime.Immutable
import java.util.Locale

@Immutable
data class IndonesianCity(
    val name: String,
    val province: String,
    val island: String,
    val lat: Double,
    val lng: Double,
)

/**
 * Katalog kota & kabupaten utama di seluruh 38 provinsi Indonesia (100% lokal / offline).
 * Dipakai oleh pemilih kota cepat di tab Faskes serta fallback pencarian alamat offline.
 */
object IndonesiaCityCatalog {
    val REGIONS = listOf("Semua", "Jawa", "Sumatera", "Kalimantan", "Sulawesi", "Bali & Nusra", "Maluku & Papua")

    val ALL_CITIES: List<IndonesianCity> = listOf(
        // Sumatera
        IndonesianCity("Banda Aceh", "Aceh", "Sumatera", 5.5483, 95.3238),
        IndonesianCity("Lhokseumawe", "Aceh", "Sumatera", 5.1801, 97.1507),
        IndonesianCity("Langsa", "Aceh", "Sumatera", 4.4683, 97.9683),
        IndonesianCity("Sabang", "Aceh", "Sumatera", 5.8931, 95.3214),
        IndonesianCity("Medan", "Sumatera Utara", "Sumatera", 3.5952, 98.6722),
        IndonesianCity("Binjai", "Sumatera Utara", "Sumatera", 3.6001, 98.4854),
        IndonesianCity("Pematangsiantar", "Sumatera Utara", "Sumatera", 2.9595, 99.0687),
        IndonesianCity("Tebing Tinggi", "Sumatera Utara", "Sumatera", 3.3285, 99.1625),
        IndonesianCity("Sibolga", "Sumatera Utara", "Sumatera", 1.7427, 98.7792),
        IndonesianCity("Padangsidimpuan", "Sumatera Utara", "Sumatera", 1.3775, 99.2719),
        IndonesianCity("Padang", "Sumatera Barat", "Sumatera", -0.9471, 100.4172),
        IndonesianCity("Bukittinggi", "Sumatera Barat", "Sumatera", -0.3056, 100.3692),
        IndonesianCity("Payakumbuh", "Sumatera Barat", "Sumatera", -0.2202, 100.6309),
        IndonesianCity("Solok", "Sumatera Barat", "Sumatera", -0.7931, 100.6531),
        IndonesianCity("Pekanbaru", "Riau", "Sumatera", 0.5071, 101.4478),
        IndonesianCity("Dumai", "Riau", "Sumatera", 1.6671, 101.4432),
        IndonesianCity("Tanjungpinang", "Kepulauan Riau", "Sumatera", 0.9186, 104.4665),
        IndonesianCity("Batam", "Kepulauan Riau", "Sumatera", 1.0456, 104.0305),
        IndonesianCity("Jambi", "Jambi", "Sumatera", -1.6101, 103.6131),
        IndonesianCity("Sungai Penuh", "Jambi", "Sumatera", -2.0604, 101.3917),
        IndonesianCity("Palembang", "Sumatera Selatan", "Sumatera", -2.9761, 104.7754),
        IndonesianCity("Lubuklinggau", "Sumatera Selatan", "Sumatera", -3.2967, 102.8617),
        IndonesianCity("Prabumulih", "Sumatera Selatan", "Sumatera", -3.4328, 104.2356),
        IndonesianCity("Pagar Alam", "Sumatera Selatan", "Sumatera", -4.0209, 103.2494),
        IndonesianCity("Bengkulu", "Bengkulu", "Sumatera", -3.7928, 102.2608),
        IndonesianCity("Bandar Lampung", "Lampung", "Sumatera", -5.4500, 105.2667),
        IndonesianCity("Metro", "Lampung", "Sumatera", -5.1131, 105.3067),
        IndonesianCity("Pangkalpinang", "Kepulauan Bangka Belitung", "Sumatera", -2.1316, 106.1169),

        // Jawa
        IndonesianCity("Jakarta Pusat", "DKI Jakarta", "Jawa", -6.1865, 106.8341),
        IndonesianCity("Jakarta Selatan", "DKI Jakarta", "Jawa", -6.2615, 106.8106),
        IndonesianCity("Jakarta Barat", "DKI Jakarta", "Jawa", -6.1683, 106.7588),
        IndonesianCity("Jakarta Timur", "DKI Jakarta", "Jawa", -6.2250, 106.9004),
        IndonesianCity("Jakarta Utara", "DKI Jakarta", "Jawa", -6.1384, 106.8640),
        IndonesianCity("Jakarta", "DKI Jakarta", "Jawa", -6.2088, 106.8456),
        IndonesianCity("Serang", "Banten", "Jawa", -6.1200, 106.1503),
        IndonesianCity("Tangerang", "Banten", "Jawa", -6.1702, 106.6403),
        IndonesianCity("Tangerang Selatan", "Banten", "Jawa", -6.2886, 106.7179),
        IndonesianCity("Cilegon", "Banten", "Jawa", -6.0025, 106.0111),
        IndonesianCity("Bandung", "Jawa Barat", "Jawa", -6.9175, 107.6191),
        IndonesianCity("Bekasi", "Jawa Barat", "Jawa", -6.2383, 106.9756),
        IndonesianCity("Bogor", "Jawa Barat", "Jawa", -6.5971, 106.8060),
        IndonesianCity("Depok", "Jawa Barat", "Jawa", -6.4025, 106.7942),
        IndonesianCity("Cimahi", "Jawa Barat", "Jawa", -6.8722, 107.5425),
        IndonesianCity("Cirebon", "Jawa Barat", "Jawa", -6.7320, 108.5523),
        IndonesianCity("Sukabumi", "Jawa Barat", "Jawa", -6.9277, 106.9300),
        IndonesianCity("Tasikmalaya", "Jawa Barat", "Jawa", -7.3274, 108.2207),
        IndonesianCity("Banjar", "Jawa Barat", "Jawa", -7.3747, 108.5326),
        IndonesianCity("Karawang", "Jawa Barat", "Jawa", -6.3054, 107.3075),
        IndonesianCity("Garut", "Jawa Barat", "Jawa", -7.2279, 107.9087),
        IndonesianCity("Semarang", "Jawa Tengah", "Jawa", -6.9667, 110.4167),
        IndonesianCity("Surakarta (Solo)", "Jawa Tengah", "Jawa", -7.5755, 110.8243),
        IndonesianCity("Magelang", "Jawa Tengah", "Jawa", -7.4797, 110.2177),
        IndonesianCity("Salatiga", "Jawa Tengah", "Jawa", -7.3305, 110.5084),
        IndonesianCity("Pekalongan", "Jawa Tengah", "Jawa", -6.8898, 109.6746),
        IndonesianCity("Tegal", "Jawa Tengah", "Jawa", -6.8694, 109.1402),
        IndonesianCity("Purwokerto", "Jawa Tengah", "Jawa", -7.4244, 109.2302),
        IndonesianCity("Kudus", "Jawa Tengah", "Jawa", -6.8048, 110.8405),
        IndonesianCity("Cilacap", "Jawa Tengah", "Jawa", -7.7279, 109.0079),
        IndonesianCity("Klaten", "Jawa Tengah", "Jawa", -7.7058, 110.6064),
        IndonesianCity("Yogyakarta", "DI Yogyakarta", "Jawa", -7.7956, 110.3695),
        IndonesianCity("Sleman", "DI Yogyakarta", "Jawa", -7.7160, 110.3556),
        IndonesianCity("Bantul", "DI Yogyakarta", "Jawa", -7.8897, 110.3289),
        IndonesianCity("Gunungkidul", "DI Yogyakarta", "Jawa", -7.9675, 110.6020),
        IndonesianCity("Kulon Progo", "DI Yogyakarta", "Jawa", -7.8617, 110.1612),
        IndonesianCity("Surabaya", "Jawa Timur", "Jawa", -7.2575, 112.7521),
        IndonesianCity("Malang", "Jawa Timur", "Jawa", -7.9666, 112.6326),
        IndonesianCity("Batu", "Jawa Timur", "Jawa", -7.8671, 112.5239),
        IndonesianCity("Kediri", "Jawa Timur", "Jawa", -7.8480, 112.0178),
        IndonesianCity("Blitar", "Jawa Timur", "Jawa", -8.0955, 112.1609),
        IndonesianCity("Madiun", "Jawa Timur", "Jawa", -7.6298, 111.5239),
        IndonesianCity("Mojokerto", "Jawa Timur", "Jawa", -7.4722, 112.4336),
        IndonesianCity("Pasuruan", "Jawa Timur", "Jawa", -7.6453, 112.9075),
        IndonesianCity("Probolinggo", "Jawa Timur", "Jawa", -7.7543, 113.2159),
        IndonesianCity("Jember", "Jawa Timur", "Jawa", -8.1845, 113.6681),
        IndonesianCity("Banyuwangi", "Jawa Timur", "Jawa", -8.2192, 114.3691),
        IndonesianCity("Sidoarjo", "Jawa Timur", "Jawa", -7.4478, 112.7183),
        IndonesianCity("Gresik", "Jawa Timur", "Jawa", -7.1566, 112.6555),

        // Bali & Nusa Tenggara
        IndonesianCity("Denpasar", "Bali", "Bali & Nusra", -8.6705, 115.2126),
        IndonesianCity("Badung", "Bali", "Bali & Nusra", -8.5819, 115.1771),
        IndonesianCity("Gianyar", "Bali", "Bali & Nusra", -8.5441, 115.3255),
        IndonesianCity("Singaraja", "Bali", "Bali & Nusra", -8.1120, 115.0882),
        IndonesianCity("Mataram", "Nusa Tenggara Barat", "Bali & Nusra", -8.5833, 116.1167),
        IndonesianCity("Bima", "Nusa Tenggara Barat", "Bali & Nusra", -8.4606, 118.7267),
        IndonesianCity("Sumbawa Besar", "Nusa Tenggara Barat", "Bali & Nusra", -8.4932, 117.4202),
        IndonesianCity("Kupang", "Nusa Tenggara Timur", "Bali & Nusra", -10.1772, 123.6070),
        IndonesianCity("Labuan Bajo", "Nusa Tenggara Timur", "Bali & Nusra", -8.4964, 119.8877),
        IndonesianCity("Ende", "Nusa Tenggara Timur", "Bali & Nusra", -8.8432, 121.6623),
        IndonesianCity("Maumere", "Nusa Tenggara Timur", "Bali & Nusra", -8.6199, 122.2126),

        // Kalimantan
        IndonesianCity("Pontianak", "Kalimantan Barat", "Kalimantan", -0.0263, 109.3425),
        IndonesianCity("Singkawang", "Kalimantan Barat", "Kalimantan", 0.9062, 108.9872),
        IndonesianCity("Palangka Raya", "Kalimantan Tengah", "Kalimantan", -2.2161, 113.9135),
        IndonesianCity("Sampit", "Kalimantan Tengah", "Kalimantan", -2.5364, 112.9502),
        IndonesianCity("Banjarmasin", "Kalimantan Selatan", "Kalimantan", -3.3186, 114.5944),
        IndonesianCity("Banjarbaru", "Kalimantan Selatan", "Kalimantan", -3.4401, 114.8300),
        IndonesianCity("Samarinda", "Kalimantan Timur", "Kalimantan", -0.5022, 117.1536),
        IndonesianCity("Balikpapan", "Kalimantan Timur", "Kalimantan", -1.2379, 116.8529),
        IndonesianCity("Bontang", "Kalimantan Timur", "Kalimantan", 0.1333, 117.5000),
        IndonesianCity("Tanjung Selor", "Kalimantan Utara", "Kalimantan", 2.8375, 117.3653),
        IndonesianCity("Tarakan", "Kalimantan Utara", "Kalimantan", 3.3274, 117.5785),

        // Sulawesi
        IndonesianCity("Manado", "Sulawesi Utara", "Sulawesi", 1.4748, 124.8421),
        IndonesianCity("Bitung", "Sulawesi Utara", "Sulawesi", 1.4404, 125.1217),
        IndonesianCity("Tomohon", "Sulawesi Utara", "Sulawesi", 1.3236, 124.8392),
        IndonesianCity("Kotamobagu", "Sulawesi Utara", "Sulawesi", 0.7277, 124.3075),
        IndonesianCity("Gorontalo", "Gorontalo", "Sulawesi", 0.5435, 123.0568),
        IndonesianCity("Palu", "Sulawesi Tengah", "Sulawesi", -0.9003, 119.8780),
        IndonesianCity("Luwuk", "Sulawesi Tengah", "Sulawesi", -0.9516, 122.7875),
        IndonesianCity("Mamuju", "Sulawesi Barat", "Sulawesi", -2.6770, 118.8869),
        IndonesianCity("Makassar", "Sulawesi Selatan", "Sulawesi", -5.1477, 119.4327),
        IndonesianCity("Parepare", "Sulawesi Selatan", "Sulawesi", -4.0135, 119.6255),
        IndonesianCity("Palopo", "Sulawesi Selatan", "Sulawesi", -2.9925, 120.1970),
        IndonesianCity("Kendari", "Sulawesi Tenggara", "Sulawesi", -3.9985, 122.5129),
        IndonesianCity("Baubau", "Sulawesi Tenggara", "Sulawesi", -5.4633, 122.6022),

        // Maluku & Papua
        IndonesianCity("Ambon", "Maluku", "Maluku & Papua", -3.6954, 128.1814),
        IndonesianCity("Tual", "Maluku", "Maluku & Papua", -5.6376, 132.7420),
        IndonesianCity("Ternate", "Maluku Utara", "Maluku & Papua", 0.7893, 127.3765),
        IndonesianCity("Tidore Kepulauan", "Maluku Utara", "Maluku & Papua", 0.6844, 127.4008),
        IndonesianCity("Sofifi", "Maluku Utara", "Maluku & Papua", 0.7372, 127.5588),
        IndonesianCity("Jayapura", "Papua", "Maluku & Papua", -2.5916, 140.6690),
        IndonesianCity("Biak", "Papua", "Maluku & Papua", -1.1767, 136.0820),
        IndonesianCity("Manokwari", "Papua Barat", "Maluku & Papua", -0.8615, 134.0620),
        IndonesianCity("Sorong", "Papua Barat Daya", "Maluku & Papua", -0.8762, 131.2558),
        IndonesianCity("Nabire", "Papua Tengah", "Maluku & Papua", -3.3666, 135.4959),
        IndonesianCity("Timika", "Papua Tengah", "Maluku & Papua", -4.5468, 136.8837),
        IndonesianCity("Wamena", "Papua Pegunungan", "Maluku & Papua", -4.0942, 138.9410),
        IndonesianCity("Merauke", "Papua Selatan", "Maluku & Papua", -8.4932, 140.4018),
    ).sortedBy { it.name }

    private val idLocale = Locale.forLanguageTag("id-ID")

    fun findByQuery(query: String): IndonesianCity? {
        val clean = query.trim().lowercase(idLocale)
        if (clean.isEmpty()) return null
        val normalized = when (clean) {
            "jogja" -> "yogyakarta"
            "solo" -> "surakarta"
            else -> clean
        }
        return ALL_CITIES.firstOrNull { it.name.lowercase(idLocale) == normalized }
            ?: ALL_CITIES.firstOrNull { it.name.lowercase(idLocale).contains(normalized) }
            ?: ALL_CITIES.firstOrNull { it.province.lowercase(idLocale).contains(normalized) }
    }
}
