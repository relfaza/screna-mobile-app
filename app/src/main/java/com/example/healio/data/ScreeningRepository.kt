package com.example.healio.data

import com.example.healio.data.local.ScreeningDao
import com.example.healio.data.local.ScreeningEntity
import com.example.healio.domain.complaintLabel
import com.example.healio.domain.model.ScreeningResult
import com.example.healio.reminder.ReminderScheduler
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow

data class StoredScreening(
    val entity: ScreeningEntity,
    val result: ScreeningResult,
    val answers: Map<String, Boolean>,
)

class ScreeningRepository(
    private val dao: ScreeningDao,
    private val gson: Gson,
    private val reminders: ReminderScheduler,
) {
    fun observeHistory(): Flow<List<ScreeningEntity>> = dao.observeAll()

    suspend fun save(
        category: String,
        answers: Map<String, Boolean>,
        result: ScreeningResult,
        durationSeconds: Int,
        remindersEnabled: Boolean,
    ): Long {
        val now = System.currentTimeMillis()
        val reminderHours = result.triage.reminderHours
        val nextCheckAt = if (remindersEnabled && reminderHours != null) now + reminderHours * 3_600_000L else null
        val label = complaintLabel(category)
        val id = dao.insert(
            ScreeningEntity(
                createdAt = now,
                complaintCategory = category,
                complaintLabel = label,
                triageCode = result.triageCode,
                triageName = result.triage.name,
                primaryDiseaseName = result.primarySuspected?.name,
                isRedFlag = result.hasRedFlag,
                kbVersion = result.kbVersion,
                durationSeconds = durationSeconds,
                nextCheckAt = nextCheckAt,
                resultJson = gson.toJson(result),
                answersJson = gson.toJson(answers),
            )
        )
        if (nextCheckAt != null && reminderHours != null) reminders.schedule(id, label, reminderHours.toLong())
        return id
    }

    suspend fun get(id: Long): StoredScreening? {
        val e = dao.get(id) ?: return null
        val answersType = object : TypeToken<Map<String, Boolean>>() {}.type
        return StoredScreening(
            entity = e,
            result = gson.fromJson(e.resultJson, ScreeningResult::class.java),
            answers = gson.fromJson(e.answersJson, answersType),
        )
    }

    suspend fun delete(id: Long) {
        reminders.cancel(id)
        dao.delete(id)
    }
}
