package com.example.healio.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Penyimpanan foto profil lokal 100% di penyimpanan internal aplikasi (`filesDir/avatars`).
 * Tidak membutuhkan izin penyimpanan eksternal karena memakai Android System Photo Picker.
 */
object ProfilePhotoStorage {
    private const val TARGET_SIZE_PX = 320
    private const val JPEG_QUALITY = 88

    fun photoFile(context: Context, userId: Long): File {
        val dir = File(context.filesDir, "avatars").apply { mkdirs() }
        return File(dir, "profile_${userId}.jpg")
    }

    suspend fun loadBitmap(context: Context, userId: Long): Bitmap? = withContext(Dispatchers.IO) {
        val file = photoFile(context, userId)
        if (!file.exists() || file.length() == 0L) return@withContext null
        runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    suspend fun saveFromUri(context: Context, userId: Long, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            // 1. Baca dimensi asli terlebih dahulu untuk mencegah OOM
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > TARGET_SIZE_PX * 2 &&
                (bounds.outHeight / sampleSize) > TARGET_SIZE_PX * 2
            ) {
                sampleSize *= 2
            }

            // 2. Decode dengan ukuran hemat memori
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@runCatching null

            // 3. Perbaiki orientasi EXIF (jika library exif tersedia atau fallback normal)
            val rotated = applyExifRotation(context, uri, raw)

            // 4. Potong kotak tengah & ubah ukuran menjadi 320x320
            val side = minOf(rotated.width, rotated.height)
            val xOffset = (rotated.width - side) / 2
            val yOffset = (rotated.height - side) / 2
            val square = Bitmap.createBitmap(rotated, xOffset, yOffset, side, side)
            val finalBmp = if (side != TARGET_SIZE_PX) {
                Bitmap.createScaledBitmap(square, TARGET_SIZE_PX, TARGET_SIZE_PX, true)
            } else {
                square
            }

            // 5. Simpan sebagai JPEG di internal app storage
            val target = photoFile(context, userId)
            FileOutputStream(target).use { out ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            if (rotated !== raw) raw.recycle()
            if (square !== rotated && square !== finalBmp) square.recycle()
            finalBmp
        }.getOrNull()
    }

    suspend fun deletePhoto(context: Context, userId: Long): Boolean = withContext(Dispatchers.IO) {
        val file = photoFile(context, userId)
        !file.exists() || file.delete()
    }

    private fun applyExifRotation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return bitmap
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
