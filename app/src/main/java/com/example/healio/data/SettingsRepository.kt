package com.example.healio.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.healio.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "healio_settings")

data class Settings(
    val disclaimerAccepted: Boolean,
    val serverUrl: String,
    val remindersEnabled: Boolean,
    val birthYear: Int?,
    val vulnerableManual: Boolean,
    val lastSyncAt: Long?,
    val lastSyncMessage: String?,
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val disclaimer = booleanPreferencesKey("disclaimer_accepted")
        val serverUrl = stringPreferencesKey("server_url")
        val reminders = booleanPreferencesKey("reminders_enabled")
        val birthYear = intPreferencesKey("birth_year")
        val vulnerable = booleanPreferencesKey("vulnerable_manual")
        val lastSyncAt = longPreferencesKey("last_sync_at")
        val lastSyncMessage = stringPreferencesKey("last_sync_message")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            disclaimerAccepted = p[Keys.disclaimer] ?: false,
            serverUrl = p[Keys.serverUrl] ?: BuildConfig.DEFAULT_SERVER_URL,
            remindersEnabled = p[Keys.reminders] ?: true,
            birthYear = p[Keys.birthYear],
            vulnerableManual = p[Keys.vulnerable] ?: false,
            lastSyncAt = p[Keys.lastSyncAt],
            lastSyncMessage = p[Keys.lastSyncMessage],
        )
    }

    suspend fun acceptDisclaimer() = context.dataStore.edit { it[Keys.disclaimer] = true }
    suspend fun setServerUrl(url: String) = context.dataStore.edit { it[Keys.serverUrl] = url.trim() }
    suspend fun setReminders(enabled: Boolean) = context.dataStore.edit { it[Keys.reminders] = enabled }
    suspend fun setVulnerableManual(v: Boolean) = context.dataStore.edit { it[Keys.vulnerable] = v }
    suspend fun setBirthYear(year: Int?) = context.dataStore.edit {
        if (year == null) it.remove(Keys.birthYear) else it[Keys.birthYear] = year
    }
    suspend fun setLastSync(message: String) = context.dataStore.edit {
        it[Keys.lastSyncAt] = System.currentTimeMillis()
        it[Keys.lastSyncMessage] = message
    }
}
