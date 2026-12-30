package com.example.healio.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.healio.data.observability.AppLogger
import com.example.healio.domain.location.OsmTileMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

enum class LocationSource { GPS, MANUAL }

/** Lokasi pengguna hasil resolusi 100% lokal di perangkat (tidak pernah dikirim ke server — UU PDP). */
@Immutable
data class ResolvedLocation(
    val latitude: Double,
    val longitude: Double,
    val displayAddress: String,
    val areaName: String,
    val source: LocationSource,
)

/**
 * Kontrak akses lokasi perangkat & pencarian alamat (T12 OOP — mudah diuji dengan [FakeLocationGateway]).
 */
interface LocationGateway {
    suspend fun fetchCurrentGpsLocation(): Result<ResolvedLocation>
    suspend fun searchAddress(query: String): Result<ResolvedLocation>
}

class AndroidLocationGateway(private val context: Context) : LocationGateway {

    private val localeId = Locale.forLanguageTag("id-ID")

    override suspend fun fetchCurrentGpsLocation(): Result<ResolvedLocation> = withContext(Dispatchers.IO) {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            return@withContext Result.failure(
                SecurityException("Izin lokasi belum diberikan. Izinkan akses lokasi atau ketik nama kota/kecamatan Anda.")
            )
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext Result.failure(IllegalStateException("Layanan lokasi tidak tersedia di perangkat ini."))

        val location = getFreshOrCurrentLocation(lm)
            ?: return@withContext Result.failure(
                IllegalStateException(
                    "Sinyal lokasi belum terdeteksi. Pastikan GPS perangkat aktif atau ketik nama kecamatan/kota Anda di bawah."
                )
            )

        val addr = reverseGeocode(location.latitude, location.longitude)
        val area = addr?.subLocality?.takeIf { it.isNotBlank() }
            ?: addr?.locality?.takeIf { it.isNotBlank() }
            ?: addr?.subAdminArea?.takeIf { it.isNotBlank() }
            ?: addr?.adminArea?.takeIf { it.isNotBlank() }
            ?: "Lokasi Anda"
        val display = formatAddress(addr) ?: "Koordinat ${OsmTileMath.formatCoordinates(location.latitude, location.longitude)}"

        Result.success(
            ResolvedLocation(
                latitude = location.latitude,
                longitude = location.longitude,
                displayAddress = display,
                areaName = area,
                source = LocationSource.GPS,
            )
        )
    }

    override suspend fun searchAddress(query: String): Result<ResolvedLocation> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Masukkan minimal 2 huruf nama kecamatan atau kota."))
        }

        // 1) Coba Android Geocoder terlebih dahulu untuk alamat paling akurat.
        val geocoded = forwardGeocode(clean)
        if (geocoded != null) {
            val area = geocoded.subLocality?.takeIf { it.isNotBlank() }
                ?: geocoded.locality?.takeIf { it.isNotBlank() }
                ?: geocoded.subAdminArea?.takeIf { it.isNotBlank() }
                ?: clean
            return@withContext Result.success(
                ResolvedLocation(
                    latitude = geocoded.latitude,
                    longitude = geocoded.longitude,
                    displayAddress = formatAddress(geocoded) ?: clean,
                    areaName = area,
                    source = LocationSource.MANUAL,
                )
            )
        }

        // 2) Fallback katalog lengkap kota seluruh Indonesia (38 provinsi, 100% offline).
        val catalogHit = IndonesiaCityCatalog.findByQuery(clean)
        if (catalogHit != null) {
            return@withContext Result.success(
                ResolvedLocation(
                    latitude = catalogHit.lat,
                    longitude = catalogHit.lng,
                    displayAddress = "${catalogHit.name}, ${catalogHit.province}",
                    areaName = catalogHit.name,
                    source = LocationSource.MANUAL,
                )
            )
        }

        val key = clean.lowercase(localeId)
        val preset = INDONESIAN_CITY_PRESETS.entries.firstOrNull { (name, _) ->
            key == name || key.contains(name) || name.contains(key)
        }
        if (preset != null) {
            val (lat, lng, label) = preset.value
            return@withContext Result.success(
                ResolvedLocation(
                    latitude = lat,
                    longitude = lng,
                    displayAddress = label,
                    areaName = clean.replaceFirstChar { it.titlecase(localeId) },
                    source = LocationSource.MANUAL,
                )
            )
        }

        Result.failure(
            IllegalStateException(
                "Lokasi \"$clean\" belum ditemukan secara offline. Pastikan koneksi internet aktif atau masukkan nama kota utama (mis. Jakarta, Bandung, Yogyakarta, Surabaya)."
            )
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFreshOrCurrentLocation(lm: LocationManager): Location? {
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= 31 && lm.allProviders.contains(LocationManager.FUSED_PROVIDER)) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) add(LocationManager.NETWORK_PROVIDER)
            if (lm.allProviders.contains(LocationManager.PASSIVE_PROVIDER)) add(LocationManager.PASSIVE_PROVIDER)
        }.distinct()

        // Cek lokasi terakhir yang masih segar (<= 5 menit) agar respons instan.
        val now = System.currentTimeMillis()
        val freshestLastKnown = providers
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .maxByOrNull { it.time }

        if (freshestLastKnown != null && (now - freshestLastKnown.time) <= FRESH_LOCATION_MAX_AGE_MS) {
            return freshestLastKnown
        }

        // Minta lokasi terbaru aktif dengan batas waktu 8 detik agar tidak menggantung.
        val activeProvider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER }
        if (activeProvider != null) {
            val fresh = withTimeoutOrNull(GPS_TIMEOUT_MS) {
                requestSingleLocation(lm, activeProvider)
            }
            if (fresh != null) return fresh
        }

        // Fallback ke lastKnown jika ada (walaupun sedikit lebih lama) daripada gagal total di indoor.
        return freshestLastKnown
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleLocation(lm: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            runCatching {
                LocationManagerCompat.getCurrentLocation(
                    lm,
                    provider,
                    signal,
                    context.mainExecutor,
                ) { loc ->
                    if (cont.isActive) cont.resume(loc)
                }
            }.onFailure { err ->
                AppLogger.current.w("LocationGateway", "Gagal meminta lokasi dari $provider", err)
                if (cont.isActive) cont.resume(null)
            }
        }

    private suspend fun reverseGeocode(lat: Double, lng: Double): Address? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, localeId)
        return runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                withTimeoutOrNull(4_000L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lng, 1) { list ->
                            if (cont.isActive) cont.resume(list.firstOrNull())
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
            }
        }.getOrNull()
    }

    private suspend fun forwardGeocode(query: String): Address? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, localeId)
        val fullQuery = if (query.contains("indonesia", ignoreCase = true)) query else "$query, Indonesia"
        return runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                withTimeoutOrNull(5_000L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocationName(fullQuery, 1) { list ->
                            if (cont.isActive) cont.resume(list.firstOrNull())
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(fullQuery, 1)?.firstOrNull()
            }
        }.getOrNull()
    }

    private fun formatAddress(addr: Address?): String? {
        if (addr == null) return null
        val parts = listOfNotNull(
            addr.thoroughfare?.takeIf { it.isNotBlank() },
            addr.subLocality?.takeIf { it.isNotBlank() },
            addr.locality?.takeIf { it.isNotBlank() },
            addr.subAdminArea?.takeIf { it.isNotBlank() && it != addr.locality },
            addr.adminArea?.takeIf { it.isNotBlank() },
        ).distinct()
        return if (parts.isNotEmpty()) parts.joinToString(", ") else addr.getAddressLine(0)
    }

    companion object {
        private const val FRESH_LOCATION_MAX_AGE_MS = 5 * 60 * 1000L
        private const val GPS_TIMEOUT_MS = 8_000L

        private val INDONESIAN_CITY_PRESETS: Map<String, Triple<Double, Double, String>> = mapOf(
            "jakarta" to Triple(-6.2088, 106.8456, "Jakarta, DKI Jakarta"),
            "bandung" to Triple(-6.9175, 107.6191, "Bandung, Jawa Barat"),
            "surabaya" to Triple(-7.2575, 112.7521, "Surabaya, Jawa Timur"),
            "yogyakarta" to Triple(-7.7956, 110.3695, "Yogyakarta, DI Yogyakarta"),
            "jogja" to Triple(-7.7956, 110.3695, "Yogyakarta, DI Yogyakarta"),
            "sleman" to Triple(-7.7160, 110.3556, "Sleman, DI Yogyakarta"),
            "bantul" to Triple(-7.8897, 110.3289, "Bantul, DI Yogyakarta"),
            "semarang" to Triple(-6.9667, 110.4167, "Semarang, Jawa Tengah"),
            "solo" to Triple(-7.5755, 110.8243, "Surakarta (Solo), Jawa Tengah"),
            "surakarta" to Triple(-7.5755, 110.8243, "Surakarta, Jawa Tengah"),
            "malang" to Triple(-7.9666, 112.6326, "Malang, Jawa Timur"),
            "medan" to Triple(3.5952, 98.6722, "Medan, Sumatera Utara"),
            "makassar" to Triple(-5.1477, 119.4327, "Makassar, Sulawesi Selatan"),
            "denpasar" to Triple(-8.6705, 115.2126, "Denpasar, Bali"),
            "bali" to Triple(-8.6705, 115.2126, "Denpasar, Bali"),
            "palembang" to Triple(-2.9761, 104.7754, "Palembang, Sumatera Selatan"),
            "depok" to Triple(-6.4025, 106.7942, "Depok, Jawa Barat"),
            "bekasi" to Triple(-6.2383, 106.9756, "Bekasi, Jawa Barat"),
            "tangerang" to Triple(-6.1783, 106.6319, "Tangerang, Banten"),
            "bogor" to Triple(-6.5971, 106.8060, "Bogor, Jawa Barat"),
            "balikpapan" to Triple(-1.2379, 116.8529, "Balikpapan, Kalimantan Timur"),
            "samarinda" to Triple(-0.5022, 117.1536, "Samarinda, Kalimantan Timur"),
            "banjarmasin" to Triple(-3.3194, 114.5908, "Banjarmasin, Kalimantan Selatan"),
            "pontianak" to Triple(-0.0263, 109.3425, "Pontianak, Kalimantan Barat"),
            "manado" to Triple(1.4748, 124.8421, "Manado, Sulawesi Utara"),
            "padang" to Triple(-0.9471, 100.4172, "Padang, Sumatera Barat"),
            "pekanbaru" to Triple(0.5071, 101.4478, "Pekanbaru, Riau"),
            "lampung" to Triple(-5.4292, 105.2610, "Bandar Lampung, Lampung"),
            "batam" to Triple(1.0456, 104.0305, "Batam, Kepulauan Riau"),
            "mataram" to Triple(-8.5833, 116.1167, "Mataram, Nusa Tenggara Barat"),
            "cirebon" to Triple(-6.7320, 108.5523, "Cirebon, Jawa Barat"),
            "purwokerto" to Triple(-7.4244, 109.2396, "Purwokerto, Jawa Tengah"),
            "kediri" to Triple(-7.8480, 112.0178, "Kediri, Jawa Timur"),
            "jember" to Triple(-8.1845, 113.6681, "Jember, Jawa Timur"),
            "aceh" to Triple(5.5483, 95.3238, "Banda Aceh, Aceh"),
        )
    }
}

/** Implementasi Fake deterministik untuk unit test FacilityViewModel (T12). */
class FakeLocationGateway(
    var nextGpsResult: Result<ResolvedLocation> = Result.success(
        ResolvedLocation(
            latitude = -7.7956,
            longitude = 110.3695,
            displayAddress = "Gondokusuman, Yogyakarta, DI Yogyakarta",
            areaName = "Yogyakarta",
            source = LocationSource.GPS,
        )
    ),
    var nextSearchResult: Result<ResolvedLocation> = Result.success(
        ResolvedLocation(
            latitude = -6.9175,
            longitude = 107.6191,
            displayAddress = "Bandung, Jawa Barat",
            areaName = "Bandung",
            source = LocationSource.MANUAL,
        )
    ),
) : LocationGateway {
    var gpsCalls: Int = 0
        private set
    var searchCalls: Int = 0
        private set
    var lastQuery: String? = null
        private set

    override suspend fun fetchCurrentGpsLocation(): Result<ResolvedLocation> {
        gpsCalls++
        return nextGpsResult
    }

    override suspend fun searchAddress(query: String): Result<ResolvedLocation> {
        searchCalls++
        lastQuery = query
        return nextSearchResult
    }
}
