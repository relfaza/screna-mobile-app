package com.example.healio

import android.app.Application
import com.example.healio.data.KnowledgeBaseRepository
import com.example.healio.data.ScreeningRepository
import com.example.healio.data.SettingsRepository
import com.example.healio.data.local.HealioDatabase
import com.example.healio.reminder.ReminderScheduler
import com.google.gson.Gson

/** Kontainer dependensi sederhana (tanpa framework DI). */
class AppContainer(app: Application) {
    val gson = Gson()
    val settings = SettingsRepository(app)
    val knowledgeBase = KnowledgeBaseRepository(app, gson)
    private val database = HealioDatabase.create(app)
    val reminders = ReminderScheduler(app)
    val screenings = ScreeningRepository(database.screeningDao(), gson, reminders)
}

class HealioApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderScheduler.createChannel(this)
    }
}
