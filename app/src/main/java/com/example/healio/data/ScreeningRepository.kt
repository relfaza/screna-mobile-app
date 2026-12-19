package com.example.healio.data

import com.example.healio.data.remote.CreateShareRequest
import com.example.healio.data.remote.DoctorDto
import com.example.healio.data.remote.SaveScreeningRequest
import com.example.healio.data.remote.SaveScreeningResponse
import com.example.healio.data.remote.SessionDetailDto
import com.example.healio.data.remote.SessionSummaryDto
import com.example.healio.data.remote.ShareInfoDto
import com.example.healio.data.remote.ShareOptionsDto
import com.example.healio.domain.complaintLabel
import com.example.healio.reminder.ReminderScheduler

/**
 * Riwayat skrining dan berbagi hasil ke dokter, tersimpan di akun pasien di server Healio.
 * Skrining tetap berjalan offline; menyimpan, melihat riwayat, dan berbagi memerlukan koneksi.
 */
class ScreeningRepository(
    private val auth: AuthRepository,
    private val reminders: ReminderScheduler,
) {
    suspend fun history(): List<SessionSummaryDto> {
        return auth.authed { screenings(it) }
    }

    suspend fun detail(id: Long): SessionDetailDto {
        return auth.authed { screening(it, id) }
    }

    /**
     * Server menjalankan ulang inferensi dengan basis pengetahuan yang sedang terbit; hasil dari server
     * yang tersimpan di riwayat dan dipakai dokter.
     */
    suspend fun save(
        category: String,
        answers: Map<String, Boolean>,
        durationDays: Int,
        isVulnerable: Boolean,
        hasAlarmSigns: Boolean,
        durationSeconds: Int,
    ): SaveScreeningResponse {
        val saved = auth.authed { bearer ->
            saveScreening(
                bearer,
                SaveScreeningRequest(
                    complaintCategory = category,
                    answers = answers,
                    durationDays = durationDays,
                    isVulnerable = isVulnerable,
                    hasAlarmSigns = hasAlarmSigns,
                    durationSeconds = durationSeconds,
                    consent = true,
                ),
            )
        }
        val hours = saved.result.triage.reminderHours
        if (auth.current()?.user?.pengingatAktif == true && hours != null && hours > 0) {
            reminders.schedule(saved.id, complaintLabel(category), hours.toLong())
        }
        return saved
    }

    suspend fun delete(id: Long) {
        auth.authed { deleteScreening(it, id) }
        reminders.cancel(id)
    }

    suspend fun doctors(): List<DoctorDto> {
        return auth.authed { doctors(it) }
    }

    suspend fun share(sessionId: Long, doctorId: Long?, options: ShareOptionsDto, days: Int): ShareInfoDto {
        return auth.authed { createShare(it, CreateShareRequest(sessionId, doctorId, options, days, consent = true)) }
    }

    suspend fun revokeShare(shareId: Long): ShareInfoDto {
        return auth.authed { revokeShare(it, shareId) }
    }
}
