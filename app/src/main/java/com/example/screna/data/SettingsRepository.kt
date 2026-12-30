package com.example.screna.data

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.screna.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "screna_settings")

/** Mode tampilan aplikasi: mengikuti pengaturan sistem, selalu terang, atau selalu gelap (UX-01). */
enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Terang"),
    DARK("Gelap"),
}

/**
 * Pengaturan perangkat. Profil (tahun lahir, kelompok rentan, pengingat) dan persetujuan kini
 * tersimpan di akun server — lihat [AuthRepository].
 */
data class Settings(
    val serverUrl: String,
    val lastSyncAt: Long?,
    val lastSyncMessage: String?,
    /** Onboarding 3 slide sudah dilihat / dilewati (hanya saat pertama kali membuka aplikasi). */
    val onboardingDone: Boolean,
    /** Waktu persetujuan disclaimer awal di perangkat (epoch ms), null bila belum. */
    val initialDisclaimerAt: Long?,
    /** Kontak darurat keluarga (disimpan lokal untuk tombol Hubungi Keluarga di S5). */
    val emergencyContactName: String? = null,
    val emergencyContactPhone: String? = null,
    /** Preferensi notifikasi catatan ahli pakar (PRD DataStore). */
    val expertNoteNotifEnabled: Boolean = true,
    /** Preferensi tema tampilan aplikasi (default mengikuti sistem). */
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

/** Mendeteksi apakah aplikasi berjalan di emulator Android agar default server lokal tepat. */
fun isAndroidEmulator(): Boolean {
    val fingerprint = Build.FINGERPRINT ?: ""
    val model = Build.MODEL ?: ""
    val hardware = Build.HARDWARE ?: ""
    val product = Build.PRODUCT ?: ""
    val manufacturer = Build.MANUFACTURER ?: ""
    return fingerprint.startsWith("generic", ignoreCase = true) ||
        fingerprint.contains("vbox", ignoreCase = true) ||
        fingerprint.contains("emulator", ignoreCase = true) ||
        model.contains("Emulator", ignoreCase = true) ||
        model.contains("Android SDK built for x86", ignoreCase = true) ||
        manufacturer.contains("Genymotion", ignoreCase = true) ||
        hardware.contains("goldfish", ignoreCase = true) ||
        hardware.contains("ranchu", ignoreCase = true) ||
        product.contains("sdk_gphone", ignoreCase = true) ||
        product.contains("emulator", ignoreCase = true)
}

/** Alamat server bawaan cerdas: di build debug, HP fisik pakai 127.0.0.1:3000 (USB reverse) & emulator pakai 10.0.2.2:3000. */
fun defaultDebugAwareServerUrl(): String =
    if (BuildConfig.DEBUG && !isAndroidEmulator()) "http://127.0.0.1:3000/"
    else BuildConfig.DEFAULT_SERVER_URL

class SettingsRepository(private val context: Context) {
    private object Keys {
        val serverUrl = stringPreferencesKey("server_url")
        val lastSyncAt = longPreferencesKey("last_sync_at")
        val lastSyncMessage = stringPreferencesKey("last_sync_message")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val initialDisclaimerAt = longPreferencesKey("initial_disclaimer_at")
        val emergencyContactName = stringPreferencesKey("emergency_contact_name")
        val emergencyContactPhone = stringPreferencesKey("emergency_contact_phone")
        val expertNoteNotifEnabled = booleanPreferencesKey("expert_note_notif_enabled")
        val themeMode = stringPreferencesKey("theme_mode")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        val mode = p[Keys.themeMode]?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()
        } ?: ThemeMode.SYSTEM
        Settings(
            serverUrl = p[Keys.serverUrl] ?: defaultDebugAwareServerUrl(),
            lastSyncAt = p[Keys.lastSyncAt],
            lastSyncMessage = p[Keys.lastSyncMessage],
            onboardingDone = p[Keys.onboardingDone] ?: false,
            initialDisclaimerAt = p[Keys.initialDisclaimerAt],
            emergencyContactName = SecureCipher.decryptColumn(p[Keys.emergencyContactName]),
            emergencyContactPhone = SecureCipher.decryptColumn(p[Keys.emergencyContactPhone]),
            expertNoteNotifEnabled = p[Keys.expertNoteNotifEnabled] ?: true,
            themeMode = mode,
        )
    }

    suspend fun completeOnboarding() = context.dataStore.edit { it[Keys.onboardingDone] = true }
    suspend fun acceptInitialDisclaimer() = context.dataStore.edit {
        it[Keys.onboardingDone] = true
        it[Keys.initialDisclaimerAt] = System.currentTimeMillis()
    }

    suspend fun setServerUrl(url: String) = context.dataStore.edit { it[Keys.serverUrl] = url.trim() }
    suspend fun setLastSync(message: String) = context.dataStore.edit {
        it[Keys.lastSyncAt] = System.currentTimeMillis()
        it[Keys.lastSyncMessage] = message
    }

    suspend fun setEmergencyContact(name: String, phone: String) = context.dataStore.edit {
        val cleanPhone = phone.filter { c -> c.isDigit() || c == '+' }.take(20)
        val cleanName = name.trim().take(60)
        if (cleanPhone.isBlank()) {
            it.remove(Keys.emergencyContactName)
            it.remove(Keys.emergencyContactPhone)
        } else {
            it[Keys.emergencyContactName] = SecureCipher.encryptColumn(cleanName.ifBlank { "Keluarga" })
            it[Keys.emergencyContactPhone] = SecureCipher.encryptColumn(cleanPhone)
        }
    }

    suspend fun setExpertNoteNotifEnabled(enabled: Boolean) = context.dataStore.edit {
        it[Keys.expertNoteNotifEnabled] = enabled
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit {
        it[Keys.themeMode] = mode.name
    }
}
