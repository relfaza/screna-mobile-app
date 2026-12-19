package com.example.healio.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.healio.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "healio_settings")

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
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val serverUrl = stringPreferencesKey("server_url")
        val lastSyncAt = longPreferencesKey("last_sync_at")
        val lastSyncMessage = stringPreferencesKey("last_sync_message")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val initialDisclaimerAt = longPreferencesKey("initial_disclaimer_at")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            serverUrl = p[Keys.serverUrl] ?: BuildConfig.DEFAULT_SERVER_URL,
            lastSyncAt = p[Keys.lastSyncAt],
            lastSyncMessage = p[Keys.lastSyncMessage],
            onboardingDone = p[Keys.onboardingDone] ?: false,
            initialDisclaimerAt = p[Keys.initialDisclaimerAt],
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
}
