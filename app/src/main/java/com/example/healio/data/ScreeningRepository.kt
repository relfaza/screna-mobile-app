package com.example.healio.data

import androidx.room.withTransaction
import com.example.healio.data.local.HealioDatabase
import com.example.healio.data.local.ScreeningDao
import com.example.healio.data.local.ScreeningSessionEntity
import com.example.healio.data.remote.CreateShareRequest
import com.example.healio.data.remote.DoctorDto
import com.example.healio.data.remote.SaveScreeningRequest
import com.example.healio.data.remote.SaveScreeningResponse
import com.example.healio.data.remote.SessionDetailDto
import com.example.healio.data.remote.SessionSummaryDto
import com.example.healio.data.remote.ShareInfoDto
import com.example.healio.data.remote.ShareOptionsDto
import com.example.healio.data.repository.ScreeningRepositoryContract
import com.example.healio.domain.complaintLabel
import com.example.healio.reminder.ReminderScheduler
import java.time.Instant
import java.util.UUID

/**
 * Riwayat skrining dan berbagi hasil ke dokter, tersimpan di akun pasien di server Healio
 * sekaligus menyinkronkan cache Room agar S3 Beranda selalu mutakhir.
 */
class ScreeningRepository(
    private val auth: AuthRepository,
    private val reminders: ReminderScheduler,
    private val screeningDao: ScreeningDao? = null,
    private val database: HealioDatabase? = null,
) : ScreeningRepositoryContract {

    override suspend fun history(): List<SessionSummaryDto> {
        val remote = auth.authed { screenings(it) }
        screeningDao?.let { dao ->
            val syncBlock: suspend () -> Unit = {
                val cachedDetails = dao.getCachedDetails().associate { it.serverId to it.detailJson }
                val entities = remote.map { s ->
                    ScreeningSessionEntity(
                        localId = "server_${s.id}",
                        serverId = s.id,
                        status = ScreeningSessionEntity.STATUS_FINAL,
                        syncStatus = ScreeningSessionEntity.SYNC_SYNCED,
                        complaintCategory = s.keluhanUtama,
                        triageCode = s.triageCode,
                        triageName = s.triageName,
                        triageColor = s.triageColor,
                        isRedFlag = s.isRedFlag,
                        primarySuspectedCode = s.dugaanUtama,
                        primarySuspectedName = s.dugaanUtamaNama,
                        kbVersion = s.kbVersion,
                        draftPayloadJson = null,
                        detailJson = cachedDetails[s.id],
                        createdAtIso = s.createdAt,
                        updatedAtEpochMs = runCatching { Instant.parse(s.createdAt).toEpochMilli() }
                            .getOrElse { System.currentTimeMillis() },
                        nextCheckAtIso = s.nextCheckAt,
                        activeShares = s.activeShares,
                    )
                }
                // FUNC-06: rekonsiliasi baris SYNCED yang telah dihapus di server (tanpa menyentuh DRAFT/PENDING).
                if (remote.isEmpty()) {
                    dao.deleteAllSynced()
                } else {
                    val activeIds = remote.map { it.id }
                    if (activeIds.size <= 500) {
                        dao.deleteSyncedNotIn(activeIds)
                    } else {
                        val activeLocalIds = activeIds.mapTo(HashSet(activeIds.size)) { "server_$it" }
                        dao.getSyncedLocalIds().forEach { localId ->
                            if (localId !in activeLocalIds) dao.deleteByLocalId(localId)
                        }
                    }
                    dao.upsertAll(entities)
                }
            }
            if (database != null) database.withTransaction { syncBlock() } else syncBlock()
        }
        return remote
    }

    override suspend fun detail(id: Long): SessionDetailDto {
        return auth.authed { screening(it, id) }
    }

    /**
     * Server menjalankan ulang inferensi dengan basis pengetahuan yang sedang terbit; hasil dari server
     * yang tersimpan di riwayat dan dipakai dokter (dilindungi K9).
     */
    override suspend fun save(
        category: String,
        answers: Map<String, Boolean>,
        durationDays: Int,
        isVulnerable: Boolean,
        hasAlarmSigns: Boolean,
        durationSeconds: Int,
    ): SaveScreeningResponse {
        val clientUuid = UUID.randomUUID().toString()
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
                    clientUuid = clientUuid,
                ),
            )
        }
        val nowMs = System.currentTimeMillis()
        screeningDao?.upsert(
            ScreeningSessionEntity(
                localId = "server_${saved.id}",
                serverId = saved.id,
                status = ScreeningSessionEntity.STATUS_FINAL,
                syncStatus = ScreeningSessionEntity.SYNC_SYNCED,
                complaintCategory = complaintLabel(category),
                triageCode = saved.result.triageCode,
                triageName = saved.result.triage.name,
                triageColor = saved.result.triage.colorHex,
                isRedFlag = saved.result.hasRedFlag,
                primarySuspectedCode = saved.result.primarySuspected?.code,
                primarySuspectedName = saved.result.primarySuspected?.name,
                kbVersion = saved.result.kbVersion,
                draftPayloadJson = null,
                createdAtIso = Instant.ofEpochMilli(nowMs).toString(),
                updatedAtEpochMs = nowMs,
                nextCheckAtIso = null,
                activeShares = 0,
            )
        )
        val hours = saved.result.triage.reminderHours
        if (auth.current()?.user?.pengingatAktif == true && hours != null && hours > 0) {
            reminders.schedule(saved.id, complaintLabel(category), hours.toLong())
        }
        return saved
    }

    override suspend fun delete(id: Long) {
        auth.authed { deleteScreening(it, id) }
        screeningDao?.deleteByServerId(id)
        reminders.cancel(id)
    }

    override suspend fun doctors(): List<DoctorDto> {
        return auth.authed { doctors(it) }
    }

    override suspend fun share(sessionId: Long, doctorId: Long?, options: ShareOptionsDto, days: Int): ShareInfoDto {
        return auth.authed { createShare(it, CreateShareRequest(sessionId, doctorId, options, days, consent = true)) }
    }

    override suspend fun revokeShare(shareId: Long): ShareInfoDto {
        return auth.authed { revokeShare(it, shareId) }
    }
}
