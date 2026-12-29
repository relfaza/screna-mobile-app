package com.example.healio.data.location

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.util.LruCache
import com.example.healio.data.observability.AppLogger
import com.example.healio.domain.location.OsmTileMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Hasil pratinjau peta jalan OpenStreetMap 3×2 tile (768×512 px) beserta posisi pin tepat di koordinat pengguna.
 */
data class OsmMapPreviewData(
    val bitmap: Bitmap,
    val pinFracX: Float,
    val pinFracY: Float,
    val zoom: Int,
)

/**
 * Pengunduh & penyusun tile OpenStreetMap ringan tanpa WebView dan tanpa API key Google Cloud.
 * - Memakai shared OkHttpClient singleton + cache LRU terbatas (maks 36 tile ≈ 3 MB) agar hemat memori.
 * - Patuh OSM Tile Usage Policy dengan header User-Agent resmi.
 * - Mengembalikan null dengan aman bila offline (UI otomatis beralih ke tampilan peta koordinat lokal).
 */
class OsmMapTileLoader(private val httpClient: OkHttpClient) {

    private val tileCache = object : LruCache<String, Bitmap>(36) {}

    suspend fun loadPreview(
        lat: Double,
        lng: Double,
        zoom: Int = OsmTileMath.DEFAULT_ZOOM,
    ): OsmMapPreviewData? = withContext(Dispatchers.IO) {
        val pos = OsmTileMath.latLngToTile(lat, lng, zoom)
        // Susun grid 3 kolom × 2 baris sehingga titik pengguna berada dekat pusat pratinjau (baris atas bila fracY >= 0.5, baris bawah bila < 0.5)
        val topRowOffset = if (pos.fracY < 0.5f) -1 else 0
        val gridCols = listOf(-1, 0, 1)
        val gridRows = listOf(topRowOffset, topRowOffset + 1)

        val fetchedTiles: Map<Pair<Int, Int>, Bitmap?> = coroutineScope {
            gridRows.flatMap { dy ->
                gridCols.map { dx ->
                    async {
                        val tx = OsmTileMath.wrapTileX(pos.tileX + dx, pos.zoom)
                        val ty = OsmTileMath.clampTileY(pos.tileY + dy, pos.zoom)
                        (dx to dy) to fetchSingleTile(pos.zoom, tx, ty)
                    }
                }
            }.awaitAll().toMap()
        }

        val loadedCount = fetchedTiles.values.count { it != null }
        if (loadedCount == 0) return@withContext null

        val stitched = Bitmap.createBitmap(TILE_SIZE * 3, TILE_SIZE * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(stitched)
        gridRows.forEachIndexed { rowIdx, dy ->
            gridCols.forEachIndexed { colIdx, dx ->
                fetchedTiles[dx to dy]?.let { tile ->
                    canvas.drawBitmap(tile, (colIdx * TILE_SIZE).toFloat(), (rowIdx * TILE_SIZE).toFloat(), null)
                }
            }
        }

        // Posisi pin tepat di dalam kanvas 3×2 tile
        val pinCol = 1f + pos.fracX
        val pinRow = (if (topRowOffset == -1) 1f else 0f) + pos.fracY
        OsmMapPreviewData(
            bitmap = stitched,
            pinFracX = (pinCol / 3f).coerceIn(0.08f, 0.92f),
            pinFracY = (pinRow / 2f).coerceIn(0.10f, 0.90f),
            zoom = pos.zoom,
        )
    }

    private fun fetchSingleTile(zoom: Int, x: Int, y: Int): Bitmap? {
        val key = "$zoom/$x/$y"
        synchronized(tileCache) {
            tileCache.get(key)?.let { return it }
        }
        val req = Request.Builder()
            .url(OsmTileMath.tileUrl(zoom, x, y))
            .header("User-Agent", "ScrenaAndroid/1.0 (+https://screna.id)")
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val bytes = resp.body()?.bytes() ?: return@use null
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                synchronized(tileCache) { tileCache.put(key, bmp) }
                bmp
            }
        }.onFailure {
            AppLogger.current.w("OsmMapTileLoader", "Tile $key tidak dapat dimuat (mungkin offline)", it)
        }.getOrNull()
    }

    companion object {
        private const val TILE_SIZE = 256
    }
}
