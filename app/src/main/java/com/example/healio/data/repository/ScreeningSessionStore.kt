package com.example.healio.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.healio.data.AuthRepository
import com.example.healio.data.NetworkMonitor
import com.example.healio.data.ScreeningSyncWorker
import com.example.healio.data.SecureCipher
import com.example.healio.data.local.HealioDatabase
import com.example.healio.data.local.PendingSyncEntity
import com.example.healio.data.local.ScreeningSessionEntity
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.RawAnswerMetaDto
import com.example.healio.data.remote.SaveScreeningRequest
import com.example.healio.data.remote.ScreeningClinicalMetadataDto
import com.example.healio.data.remote.SessionAnswerDto
import com.example.healio.data.remote.SessionDetailDto
import com.example.healio.data.remote.SessionSummaryDto
import com.example.healio.data.remote.SuspectedCfMetaDto
import com.example.healio.domain.complaintLabel
import com.example.healio.domain.engine.HybridScreeningResult
import com.example.healio.domain.engine.ScreeningSubject
import com.example.healio.domain.engine.SymptomAnswer
import com.example.healio.domain.model.ScreeningResult
import com.example.healio.reminder.ReminderScheduler
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

/** Payload serialisasi draf skrining di Room untuk auto-save & resume instan O(1). */
data class ScreeningDraftPayload(
    val sessionUuid: String,
    val consentAtIso: String,
    val stepName: String,
    val subject: ScreeningSubject,
    val selectedCategories: List<String>,
    val redFlagIndex: Int,
    val symptomIndex: Int,
    val durationDays: Int?,
    val isVulnerable: Boolean,
    val hasAlarmSigns: Boolean,
    val hasDrugRiskFactor: Boolean,
    val answers: Map<String, SymptomAnswer>,
    val startedAtEpochMs: Long,
    /** Detail granular opsional (Fase 2 FUNC-03); nullable agar backward-compatible dengan draf lama. */
    val vulnerableItems: Set<String>? = null,
    val alarmSignItems: Set<String>? = null,
    val drugRiskItems: Set<String>? = null,
    /** Field K10 (jalur keluhan, pemicu E01–E11, pembuka jalur A/D, gerbang); nullable untuk kompatibilitas draf lama. */
    val primaryCategory: String? = null,
    val secondaryCategory: String? = null,
    val inSecondaryPathway: Boolean? = null,
    val selectedTriggers: Set<String>? = null,
    val hasAllergyHistory: Boolean? = null,
    val lastMealTime: String? = null,
    val chestOpenerName: String? = null,
    val painLocationName: String? = null,
    val primaryAnsweredSymptomCodes: Set<String>? = null,
    val primaryAskedTriggerCodes: Set<String>? = null,
    val skippedSymptomCodes: Set<String>? = null,
    /** Catatan alergi profil (T38/K13) & item risiko jalur yang dicentang. */
    val allergyNote: String? = null,
    val selectedRiskItemIds: Set<String>? = null,
)

data class CommitOutcome(
    val localId: String,
    val serverId: Long?,
    val syncedOnline: Boolean,
    val serverResult: ScreeningResult? = null,
    val notice: String? = null,
)

/**
 * Kontrak persistensi lokal (Room) & sinkronisasi latar belakang untuk alur S4–S6 (T08, T10, T12).
 */
interface ScreeningSessionStore {
    suspend fun saveDraft(payload: ScreeningDraftPayload)
    suspend fun loadDraft(draftId: String): ScreeningDraftPayload?
    suspend fun discardDrafts()

    /**
     * Transaksi atomik Room (< 20 ms): hapus draf, simpan sesi final + pending_sync,
     * jadwalkan FollowUpReminderWorker (T2 12 jam / T3 24 jam), dan picu background sync non-blocking.
     */
    suspend fun commitFinalSession(
        sessionUuid: String,
        consentAtIso: String,
        primaryCategory: String,
        answersBoolean: Map<String, Boolean>,
        durationDays: Int,
        isVulnerable: Boolean,
        hasAlarmSigns: Boolean,
        durationSeconds: Int,
        result: HybridScreeningResult,
        skippedAfterRedFlag: Boolean = false,
    ): CommitOutcome
}

class RoomScreeningSessionStore(
    private val context: Context,
    private val database: HealioDatabase,
    private val auth: AuthRepository,
    private val reminders: ReminderScheduler,
    private val networkMonitor: NetworkMonitor,
    private val gson: Gson,
) : ScreeningSessionStore {

    private val screeningDao = database.screeningDao()
    private val syncDao = database.syncDao()

    override suspend fun saveDraft(payload: ScreeningDraftPayload) = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val label = (payload.primaryCategory ?: payload.selectedCategories.firstOrNull())?.let(::complaintLabel) ?: "Draf Skrining"
        screeningDao.upsert(
            ScreeningSessionEntity(
                localId = payload.sessionUuid,
                serverId = null,
                status = ScreeningSessionEntity.STATUS_DRAFT,
                syncStatus = ScreeningSessionEntity.SYNC_DRAFT,
                complaintCategory = label,
                triageCode = null,
                triageName = null,
                triageColor = null,
                isRedFlag = payload.answers.any { (k, v) -> k in RED_FLAG_SET && v.asBoolean },
                primarySuspectedCode = null,
                primarySuspectedName = null,
                kbVersion = 1,
                draftPayloadJson = SecureCipher.encryptColumn(gson.toJson(payload)),
                createdAtIso = payload.consentAtIso,
                updatedAtEpochMs = nowMs,
                nextCheckAtIso = null,
                activeShares = 0,
            )
        )
    }

    override suspend fun loadDraft(draftId: String): ScreeningDraftPayload? = withContext(Dispatchers.IO) {
        val entity = screeningDao.getByLocalId(draftId) ?: screeningDao.getActiveDraft() ?: return@withContext null
        val json = SecureCipher.decryptColumn(entity.draftPayloadJson) ?: return@withContext null
        runCatching { gson.fromJson(json, ScreeningDraftPayload::class.java) }.getOrNull()
    }

    override suspend fun discardDrafts() = withContext(Dispatchers.IO) {
        screeningDao.deleteDrafts()
    }

    override suspend fun commitFinalSession(
        sessionUuid: String,
        consentAtIso: String,
        primaryCategory: String,
        answersBoolean: Map<String, Boolean>,
        durationDays: Int,
        isVulnerable: Boolean,
        hasAlarmSigns: Boolean,
        durationSeconds: Int,
        result: HybridScreeningResult,
        skippedAfterRedFlag: Boolean,
    ): CommitOutcome = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val nowIso = Instant.ofEpochMilli(nowMs).toString()
        val request = buildSaveScreeningRequest(
            sessionUuid = sessionUuid,
            primaryCategory = primaryCategory,
            answersBoolean = answersBoolean,
            durationDays = durationDays,
            isVulnerable = isVulnerable,
            hasAlarmSigns = hasAlarmSigns,
            durationSeconds = durationSeconds,
            result = result,
            skippedAfterRedFlag = skippedAfterRedFlag,
        )

        // 1. Transaksi atomik Room (< 20 ms): hapus draf + simpan FINAL + snapshot detail offline terenkripsi + pending_sync.
        val localDetail = buildDetailSnapshot(
            sessionId = 0L,
            createdAtIso = nowIso,
            primaryCategory = primaryCategory,
            durationSeconds = durationSeconds,
            result = result,
            authoritativeResult = result.baseResult,
        )
        val encryptedLocalDetail = SecureCipher.encryptColumn(gson.toJson(localDetail))

        val localEntity = ScreeningSessionEntity(
            localId = sessionUuid,
            serverId = null,
            status = ScreeningSessionEntity.STATUS_FINAL,
            syncStatus = ScreeningSessionEntity.SYNC_PENDING,
            complaintCategory = complaintLabel(primaryCategory),
            triageCode = result.triageCode,
            triageName = result.triage.name,
            triageColor = result.triage.colorHex,
            isRedFlag = result.hasRedFlag,
            primarySuspectedCode = result.primarySuspected?.code,
            primarySuspectedName = result.primarySuspected?.name,
            kbVersion = result.kbVersion,
            draftPayloadJson = null,
            detailJson = encryptedLocalDetail,
            createdAtIso = nowIso,
            updatedAtEpochMs = nowMs,
            nextCheckAtIso = null,
            activeShares = 0,
        )
        database.withTransaction {
            screeningDao.deleteDrafts()
            screeningDao.upsert(localEntity)
            syncDao.enqueue(
                PendingSyncEntity(
                    clientUuid = sessionUuid,
                    payloadJson = SecureCipher.encryptColumn(gson.toJson(request)),
                    createdAtEpochMs = nowMs,
                )
            )
        }

        // 2. Jadwalkan FollowUpReminderWorker untuk T2 (12 jam) atau T3/R20 (24 jam).
        val reminderHours = when (result.triageCode) {
            "T2" -> 12L
            "T3" -> 24L
            else -> null
        }
        val reminderActive = auth.current()?.user?.pengingatAktif == true
        if (reminderActive && reminderHours != null) {
            reminders.schedule(
                sessionId = sessionUuid.hashCode().toLong().and(0x7fffffffL).coerceAtLeast(1L),
                complaint = complaintLabel(primaryCategory),
                hours = reminderHours,
            )
        }

        // 3. Jika offline, daftarkan WorkManager agar sinkron otomatis saat online.
        if (!networkMonitor.isOnline()) {
            ScreeningSyncWorker.enqueue(context)
            return@withContext CommitOutcome(
                localId = sessionUuid,
                serverId = null,
                syncedOnline = false,
                notice = "Hasil tersimpan aman di perangkat dan akan disinkronkan otomatis saat terhubung ke internet.",
            )
        }

        // 4. Online: coba kirim idempoten segera; bila gagal tetap aman di pending_sync + WorkManager.
        try {
            val saved = auth.authed { saveScreening(it, request) }
            val syncedDetail = buildDetailSnapshot(
                sessionId = saved.id,
                createdAtIso = nowIso,
                primaryCategory = primaryCategory,
                durationSeconds = durationSeconds,
                result = result,
                authoritativeResult = saved.result,
            )
            val encryptedSyncedDetail = SecureCipher.encryptColumn(gson.toJson(syncedDetail))
            val canonicalId = "server_${saved.id}"
            database.withTransaction {
                syncDao.delete(sessionUuid)
                if (sessionUuid != canonicalId) {
                    screeningDao.deleteByLocalId(sessionUuid)
                }
                screeningDao.upsert(
                    localEntity.copy(
                        localId = canonicalId,
                        serverId = saved.id,
                        syncStatus = ScreeningSessionEntity.SYNC_SYNCED,
                        triageCode = saved.result.triageCode,
                        triageName = saved.result.triage.name,
                        triageColor = saved.result.triage.colorHex,
                        isRedFlag = saved.result.hasRedFlag,
                        primarySuspectedCode = saved.result.primarySuspected?.code ?: result.primarySuspected?.code,
                        primarySuspectedName = saved.result.primarySuspected?.name ?: result.primarySuspected?.name,
                        kbVersion = saved.result.kbVersion,
                        detailJson = encryptedSyncedDetail,
                    )
                )
            }
            // Jadwalkan ulang pengingat memakai serverId agar deep-link notifikasi membuka detail server.
            if (reminderActive && reminderHours != null) {
                reminders.schedule(saved.id, complaintLabel(primaryCategory), reminderHours)
            }
            val server = saved.result
            val kbNote = if (server.kbVersion > result.kbVersion) {
                "Tersinkron dengan server (KB v${server.kbVersion})."
            } else {
                null
            }
            CommitOutcome(
                localId = canonicalId,
                serverId = saved.id,
                syncedOnline = true,
                serverResult = server,
                notice = kbNote,
            )
        } catch (_: ApiException) {
            ScreeningSyncWorker.enqueue(context)
            CommitOutcome(
                localId = sessionUuid,
                serverId = null,
                syncedOnline = false,
                notice = "Hasil tersimpan lokal. Sinkronisasi ke server sedang menunggu koneksi stabil.",
            )
        }
    }

    /** Membangun snapshot detail sesi lokal untuk cache offline & ekspor PDF tanpa koneksi (FUNC-05). */
    private fun buildDetailSnapshot(
        sessionId: Long,
        createdAtIso: String,
        primaryCategory: String,
        durationSeconds: Int,
        result: HybridScreeningResult,
        authoritativeResult: ScreeningResult,
    ): SessionDetailDto {
        val summary = SessionSummaryDto(
            id = sessionId,
            createdAt = createdAtIso,
            keluhanUtama = complaintLabel(primaryCategory),
            triageCode = authoritativeResult.triageCode,
            triageName = authoritativeResult.triage.name,
            triageColor = authoritativeResult.triage.colorHex,
            isRedFlag = authoritativeResult.hasRedFlag,
            dugaanUtama = authoritativeResult.primarySuspected?.code ?: result.primarySuspected?.code,
            dugaanUtamaNama = authoritativeResult.primarySuspected?.name ?: result.primarySuspected?.name,
            kbVersion = authoritativeResult.kbVersion,
            nextCheckAt = null,
            activeShares = 0,
        )
        val answers = result.answerExplanations.map { item ->
            SessionAnswerDto(
                code = item.code,
                label = item.label,
                answer = item.cfUser > 0.0,
                isRedFlag = item.isRedFlag,
            )
        }
        return SessionDetailDto(
            summary = summary,
            result = authoritativeResult,
            answers = answers,
            durationSeconds = durationSeconds,
            shares = emptyList(),
        )
    }

    companion object {
        private val RED_FLAG_SET = setOf("G17", "G18", "G19", "G20", "G21", "G22", "G23")

        /**
         * Membangun payload lengkap POST /api/screenings (O(A + D)) termasuk metadata klinis
         * K4/K5/K6/K10/K13 yang aman terhadap skema validasi server (Elysia).
         */
        internal fun buildSaveScreeningRequest(
            sessionUuid: String,
            primaryCategory: String,
            answersBoolean: Map<String, Boolean>,
            durationDays: Int,
            isVulnerable: Boolean,
            hasAlarmSigns: Boolean,
            durationSeconds: Int,
            result: HybridScreeningResult,
            skippedAfterRedFlag: Boolean,
        ): SaveScreeningRequest {
            val gender = result.subject.gender?.trim()?.uppercase()?.takeIf { it == "L" || it == "P" }
            val subjectLabel = result.subject.label.trim().take(80).takeIf { it.isNotEmpty() }
            val triggers = result.triggers
                .asSequence()
                .map { it.trim().take(60) }
                .filter { it.isNotEmpty() }
                .sorted()
                .take(20)
                .toList()
                .takeIf { it.isNotEmpty() }
            val rawAnswers = result.answerExplanations
                .takeIf { it.isNotEmpty() }
                ?.associate { item ->
                    item.code to RawAnswerMetaDto(
                        label = item.rawAnswer.trim().take(120).ifEmpty { if (item.cfUser > 0.0) "Ya" else "Tidak" },
                        cfUser = item.cfUser.coerceIn(0.0, 1.0),
                    )
                }
            val suspectedCf = result.suspectedWithCf
                .take(10)
                .map { m ->
                    SuspectedCfMetaDto(
                        code = m.code.take(20),
                        name = m.name.take(120),
                        cf = m.cfScore.coerceIn(0.0, 1.0),
                    )
                }
                .takeIf { it.isNotEmpty() }
            val clinicalMetadata = ScreeningClinicalMetadataDto(
                subjectType = if (result.subject.isSelf) "SELF" else "FAMILY",
                subjectLabel = subjectLabel,
                subjectAge = result.subject.ageYears?.coerceIn(0, 120),
                subjectGender = gender,
                hasDrugRiskFactor = result.hasDrugRiskFactor,
                triggers = triggers,
                rawAnswers = rawAnswers,
                cfFinal = result.primarySuspected?.cfScore?.coerceIn(0.0, 1.0),
                suspectedCf = suspectedCf,
                skippedAfterRedFlag = skippedAfterRedFlag,
            )
            return SaveScreeningRequest(
                complaintCategory = primaryCategory,
                answers = answersBoolean,
                durationDays = durationDays,
                isVulnerable = isVulnerable,
                hasAlarmSigns = hasAlarmSigns,
                durationSeconds = durationSeconds,
                consent = true,
                clientUuid = sessionUuid,
                painLocation = result.painLocation?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
                lastMealTime = result.lastMealTime?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
                secondaryComplaintCategory = result.secondaryCategory?.trim()?.takeIf { it.isNotEmpty() },
                clinicalMetadata = clinicalMetadata,
            )
        }
    }
}

/** Implementasi Fake in-memory untuk unit test ScreeningViewModel (T12). */
class FakeScreeningSessionStore(
    initialDraft: ScreeningDraftPayload? = null,
) : ScreeningSessionStore {
    var storedDraft: ScreeningDraftPayload? = initialDraft
        private set
    var saveDraftCalls: Int = 0
        private set
    var discardDraftCalls: Int = 0
        private set
    var commitCalls: Int = 0
        private set
    var lastCommittedSkippedAfterRedFlag: Boolean = false
        private set
    var lastCommittedRequest: SaveScreeningRequest? = null
        private set
    var nextCommitServerId: Long? = 100L
    var nextCommitOnline: Boolean = true
    var nextServerResult: ScreeningResult? = null

    override suspend fun saveDraft(payload: ScreeningDraftPayload) {
        saveDraftCalls++
        storedDraft = payload
    }

    override suspend fun loadDraft(draftId: String): ScreeningDraftPayload? = storedDraft

    override suspend fun discardDrafts() {
        discardDraftCalls++
        storedDraft = null
    }

    override suspend fun commitFinalSession(
        sessionUuid: String,
        consentAtIso: String,
        primaryCategory: String,
        answersBoolean: Map<String, Boolean>,
        durationDays: Int,
        isVulnerable: Boolean,
        hasAlarmSigns: Boolean,
        durationSeconds: Int,
        result: HybridScreeningResult,
        skippedAfterRedFlag: Boolean,
    ): CommitOutcome {
        commitCalls++
        lastCommittedSkippedAfterRedFlag = skippedAfterRedFlag
        lastCommittedRequest = RoomScreeningSessionStore.buildSaveScreeningRequest(
            sessionUuid = sessionUuid,
            primaryCategory = primaryCategory,
            answersBoolean = answersBoolean,
            durationDays = durationDays,
            isVulnerable = isVulnerable,
            hasAlarmSigns = hasAlarmSigns,
            durationSeconds = durationSeconds,
            result = result,
            skippedAfterRedFlag = skippedAfterRedFlag,
        )
        storedDraft = null
        return CommitOutcome(
            localId = sessionUuid,
            serverId = if (nextCommitOnline) nextCommitServerId else null,
            syncedOnline = nextCommitOnline,
            serverResult = if (nextCommitOnline) nextServerResult else null,
            notice = if (nextCommitOnline) null else "Tersimpan lokal (antrean offline).",
        )
    }
}
