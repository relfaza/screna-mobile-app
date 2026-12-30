package com.example.screna.domain.location

import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

/**
 * Posisi tile Web Mercator (EPSG:3857) untuk pratinjau peta OpenStreetMap (O(1), pure JVM).
 * [fracX] dan [fracY] berada di rentang 0.0..1.0 sebagai posisi sub-piksel titik lokasi pada tile pusat.
 */
data class SlippyTilePos(
    val zoom: Int,
    val tileX: Int,
    val tileY: Int,
    val fracX: Float,
    val fracY: Float,
)

object OsmTileMath {
    const val MIN_ZOOM = 13
    const val DEFAULT_ZOOM = 15
    const val MAX_ZOOM = 17
    private const val MAX_LAT = 85.05112878

    /** Konversi koordinat (lat, lng) → indeks tile Slippy Map dalam O(1). */
    fun latLngToTile(lat: Double, lng: Double, zoom: Int = DEFAULT_ZOOM): SlippyTilePos {
        val z = zoom.coerceIn(1, 19)
        val clampedLat = lat.coerceIn(-MAX_LAT, MAX_LAT)
        val normalizedLng = ((lng + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        val n = (1 shl z).toDouble()

        val xExact = (normalizedLng + 180.0) / 360.0 * n
        val latRad = clampedLat * PI / 180.0
        val yExact = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n

        val maxIdx = (1 shl z) - 1
        val tileX = floor(xExact).toInt().coerceIn(0, maxIdx)
        val tileY = floor(yExact).toInt().coerceIn(0, maxIdx)
        val fracX = (xExact - tileX).toFloat().coerceIn(0f, 1f)
        val fracY = (yExact - tileY).toFloat().coerceIn(0f, 1f)

        return SlippyTilePos(zoom = z, tileX = tileX, tileY = tileY, fracX = fracX, fracY = fracY)
    }

    /** Membungkus indeks X secara aman untuk grid 3×2 lintas antimeridian. */
    fun wrapTileX(x: Int, zoom: Int): Int {
        val n = 1 shl zoom.coerceIn(1, 19)
        return ((x % n) + n) % n
    }

    fun clampTileY(y: Int, zoom: Int): Int {
        val maxIdx = (1 shl zoom.coerceIn(1, 19)) - 1
        return y.coerceIn(0, maxIdx)
    }

    fun tileUrl(zoom: Int, x: Int, y: Int): String =
        "https://tile.openstreetmap.org/$zoom/$x/$y.png"

    fun formatCoordinates(lat: Double, lng: Double): String =
        String.format(Locale.US, "%.4f°, %.4f°", lat, lng)
}
