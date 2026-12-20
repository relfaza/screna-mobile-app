package com.example.healio.data.observability

import android.util.Log
import com.example.healio.BuildConfig

/**
 * Abstraksi logging terstruktur bebas-PII/PHI (OBS-02).
 *
 * ATURAN KEAMANAN: DILARANG meneruskan token, kata sandi, email, nomor HP, nama pasien,
 * atau jawaban gejala ke method ini. Hanya log kode error, nama komponen, dan tipe exception.
 *
 * Saat kelak siap rilis publik, cukup ganti implementasi [default] atau bungkus dengan
 * Crashlytics/Sentry tanpa menyentuh kode bisnis.
 */
interface AppLogger {
    fun d(tag: String, message: String)
    fun w(tag: String, message: String, throwable: Throwable? = null)
    fun e(tag: String, message: String, throwable: Throwable? = null)

    companion object {
        @Volatile
        var current: AppLogger = DefaultAppLogger()
    }
}

private class DefaultAppLogger : AppLogger {
    override fun d(tag: String, message: String) {
        if (BuildConfig.DEBUG) runCatching { Log.d(tag, message) }
    }

    override fun w(tag: String, message: String, throwable: Throwable?) {
        if (BuildConfig.DEBUG) runCatching { Log.w(tag, message, throwable) }
    }

    override fun e(tag: String, message: String, throwable: Throwable?) {
        if (BuildConfig.DEBUG) runCatching { Log.e(tag, message, throwable) }
    }
}
