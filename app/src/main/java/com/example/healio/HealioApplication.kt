package com.example.healio

import android.app.Application
import com.example.healio.data.AuthRepository
import com.example.healio.data.KbSyncScheduler
import com.example.healio.data.KnowledgeBaseRepository
import com.example.healio.data.ScreeningRepository
import com.example.healio.data.SettingsRepository
import com.example.healio.data.SyncResult
import com.example.healio.data.remote.HealioClient
import com.example.healio.reminder.ReminderScheduler
import com.google.gson.Gson
import kotlinx.coroutines.flow.first

/** Kontainer dependensi sederhana (tanpa framework DI). */
class AppContainer(app: Application) {
    val gson = Gson()
    val settings = SettingsRepository(app)
    val knowledgeBase = KnowledgeBaseRepository(app, gson)
    val reminders = ReminderScheduler(app)
    val client = HealioClient(settings, gson)
    val auth = AuthRepository(app, gson, client, settings)
    val screenings = ScreeningRepository(auth, reminders)

    init {
        // Sesi berakhir (keluar, refresh ditolak, akun dinonaktifkan) → pengingat kontrol akun ini dibatalkan.
        auth.onSessionEnded = { reminders.cancelAll() }
    }

    suspend fun signOut(message: String? = null) = auth.signOut(message)

    /** Mengunduh basis pengetahuan terbit terbaru dari server dan mencatat hasilnya. */
    suspend fun syncKnowledgeBase(): SyncResult {
        val result = knowledgeBase.sync(settings.settings.first().serverUrl)
        settings.setLastSync(
            when (result) {
                is SyncResult.Updated -> "Diperbarui dari v${result.from} ke v${result.to}."
                is SyncResult.UpToDate -> "Sudah versi terbaru (v${result.version})."
                is SyncResult.Failed -> result.message
            }
        )
        return result
    }
}

class HealioApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderScheduler.createChannel(this)
        KbSyncScheduler.schedule(this)
    }
}
