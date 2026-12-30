package com.example.healio.data.repository

import androidx.room.withTransaction
import com.example.healio.data.AuthRepository
import com.example.healio.data.KnowledgeBaseRepository
import com.example.healio.data.SecureCipher
import com.example.healio.data.SyncResult
import com.example.healio.data.observability.AppLogger
import com.example.healio.data.local.EducationEntity
import com.example.healio.data.local.HealioDatabase
import com.example.healio.data.local.NotificationEntity
import com.example.healio.data.local.PendingSyncEntity
import com.example.healio.data.local.ScreeningSessionEntity
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.HomeEducationDto
import com.example.healio.data.remote.NotificationDto
import com.example.healio.data.remote.SaveScreeningRequest
import com.example.healio.data.remote.SessionSummaryDto
import com.example.healio.domain.complaintLabel
import com.example.healio.domain.model.DiseaseInfo
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.time.Instant

/**
 * Kontrak data untuk S3 Beranda, Edukasi, Notifikasi, dan Draf Skrining (Stale-While-Revalidate).
 */
interface HomeRepository {
    fun observeHomeSnapshot(): Flow<HomeSnapshot>
    fun observeEducationList(): Flow<List<EducationItem>>
    fun observeEducationByCode(diseaseCode: String): Flow<EducationItem?>
    fun observeNotifications(): Flow<List<NotificationItem>>

    /** Pastikan cache edukasi terisi minimal dari KB bawaan agar langsung siap offline. */
    suspend fun seedEducationIfEmpty()

    /** Segarkan cache edukasi penyakit di Room dari KB terbaru setelah sinkronisasi KB berhasil. */
    suspend fun refreshEducationFromKnowledgeBase()

    /** Segarkan seluruh daftar notifikasi pasien (catatan Pakar & pengingat) dari GET /api/notifications. */
    suspend fun refreshNotifications()

    /**
     * Alur sinkronisasi Beranda sesuai diagram:
     * 1) Drain Pending Sync Queue secara idempoten bila online.
     * 2) Fetch GET /api/home (silent refresh otomatis bila 401; fallback ke endpoint eksisting bila 404).
     * 3) Upsert cache Room + sinkronkan KB bila versi server lebih baru (melewati cek keselamatan K9).
     */
    suspend fun syncAndRefresh(isOnline: Boolean): HomeSyncOutcome

    suspend fun getActiveDraft(): ScreeningDraft?
    suspend fun saveDraft(draft: ScreeningDraft)
    suspend fun discardActiveDraft()
    suspend fun markNotificationRead(id: Long)
}

class OfflineFirstHomeRepository(
    private val database: HealioDatabase,
    private val auth: AuthRepository,
    private val knowledgeBase: KnowledgeBaseRepository,
    private val gson: Gson,
    private val onSyncKnowledgeBase: suspend () -> SyncResult,
) : HomeRepository {

    private val screeningDao = database.screeningDao()
    private val syncDao = database.syncDao()
    private val notificationDao = database.notificationDao()
    private val educationDao = database.educationDao()

    /** Single-flight mutex agar pull-to-refresh / retry tidak memicu request paralel ganda. */
    private val syncMutex = Mutex()
    private val stringListType = object : TypeToken<List<String>>() {}.type

    override fun observeHomeSnapshot(): Flow<HomeSnapshot> = combine(
        screeningDao.observeLatestFinal(),
        screeningDao.observeActiveDraft(),
        educationDao.observeAll(),
        notificationDao.observeUnreadCount(),
        syncDao.observePendingCount(),
    ) { latest, draft, educations, unreadCount, pendingCount ->
        HomeSnapshot(
            lastSession = latest?.toLastSessionSummary(),
            activeDraft = draft?.toScreeningDraft(),
            educationItems = educations.map { it.toEducationItem() },
            unreadNotifCount = unreadCount,
            pendingSyncCount = pendingCount,
            hasLocalData = latest != null || educations.isNotEmpty() || draft != null,
        )
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    override fun observeEducationList(): Flow<List<EducationItem>> =
        educationDao.observeAll()
            .map { list -> list.map { it.toEducationItem() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.IO)

    override fun observeEducationByCode(diseaseCode: String): Flow<EducationItem?> =
        educationDao.observeByCode(diseaseCode)
            .map { it?.toEducationItem() }
            .distinctUntilChanged()
            .flowOn(Dispatchers.IO)

    override fun observeNotifications(): Flow<List<NotificationItem>> =
        notificationDao.observeAll()
            .map { list -> list.map { it.toNotificationItem() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.IO)

    override suspend fun seedEducationIfEmpty() = withContext(Dispatchers.IO) {
        if (educationDao.count() > 0) return@withContext
        val kb = runCatching { knowledgeBase.current() }.getOrNull() ?: return@withContext
        val entities = kb.diseases.map { it.toEducationEntity(kb.version) }
        if (entities.isNotEmpty()) educationDao.upsertAll(entities)
    }

    override suspend fun refreshEducationFromKnowledgeBase() = withContext(Dispatchers.IO) {
        val kb = runCatching { knowledgeBase.current() }.getOrNull() ?: return@withContext
        val entities = kb.diseases.map { it.toEducationEntity(kb.version) }
        if (entities.isNotEmpty()) educationDao.upsertAll(entities)
    }

    override suspend fun refreshNotifications() = withContext(Dispatchers.IO) {
        val remote = runCatching { auth.authed { notifications(it) } }.getOrNull() ?: return@withContext
        if (remote.isNotEmpty()) {
            notificationDao.upsertAll(remote.map { it.toNotificationEntity() })
        }
    }

    override suspend fun syncAndRefresh(isOnline: Boolean): HomeSyncOutcome = withContext(Dispatchers.IO) {
        seedEducationIfEmpty()
        if (!isOnline) {
            return@withContext HomeSyncOutcome.OfflineOrError(
                "Tidak ada koneksi internet. Menampilkan data tersimpan; tombol darurat 119 tetap aktif."
            )
        }
        if (!syncMutex.tryLock()) return@withContext HomeSyncOutcome.SkippedBusy
        try {
            // Langkah 1: Drain Pending Sync Queue (FIFO, idempoten via clientUuid).
            val syncedPending = drainPendingQueue()

            // Langkah 2: Fetch agregat GET /api/home (fallback aman bila backend belum merilis T23).
            val kbUpdated = fetchHomeAndUpdateCache()
            HomeSyncOutcome.Synced(syncedPendingCount = syncedPending, kbUpdated = kbUpdated)
        } catch (e: ApiException) {
            if (e.status == 401) {
                HomeSyncOutcome.SessionExpired
            } else {
                HomeSyncOutcome.OfflineOrError(
                    e.message ?: "Server sedang bermasalah. Menampilkan data tersimpan."
                )
            }
        } catch (_: Exception) {
            HomeSyncOutcome.OfflineOrError("Gagal memperbarui data Beranda. Menampilkan data tersimpan.")
        } finally {
            syncMutex.unlock()
        }
    }

    override suspend fun getActiveDraft(): ScreeningDraft? = withContext(Dispatchers.IO) {
        screeningDao.getActiveDraft()?.toScreeningDraft()
    }

    override suspend fun saveDraft(draft: ScreeningDraft) = withContext(Dispatchers.IO) {
        val nowIso = Instant.ofEpochMilli(draft.updatedAtEpochMs).toString()
        val kbVersion = runCatching { knowledgeBase.current().version }.getOrDefault(1)
        screeningDao.upsert(
            ScreeningSessionEntity(
                localId = draft.localId,
                serverId = null,
                status = ScreeningSessionEntity.STATUS_DRAFT,
                syncStatus = ScreeningSessionEntity.SYNC_DRAFT,
                complaintCategory = draft.complaintCategory,
                triageCode = null,
                triageName = null,
                triageColor = null,
                isRedFlag = false,
                primarySuspectedCode = null,
                primarySuspectedName = null,
                kbVersion = kbVersion,
                draftPayloadJson = draft.payloadJson?.let(SecureCipher::encryptColumn),
                createdAtIso = nowIso,
                updatedAtEpochMs = draft.updatedAtEpochMs,
                nextCheckAtIso = null,
                activeShares = 0,
            )
        )
    }

    override suspend fun discardActiveDraft() = withContext(Dispatchers.IO) {
        screeningDao.deleteDrafts()
    }

    override suspend fun markNotificationRead(id: Long): Unit = withContext(Dispatchers.IO) {
        // Optimistic update lokal agar UI langsung responsif O(1).
        notificationDao.markRead(id)
        runCatching { auth.authed { markNotificationRead(it, id) } }
        Unit
    }

    // ------------------------------------------------------------ internal sync helpers

    /**
     * Mengirim batch sesi tertunda (O(K) untuk batch K <= 20) dengan idempotency key [PendingSyncEntity.clientUuid].
     * Menghentikan drain segera bila koneksi putus atau sesi 401 agar tidak membuang retry.
     */
    private suspend fun drainPendingQueue(): Int {
        val batch = syncDao.getPendingBatch(limit = 20)
        if (batch.isEmpty()) return 0
        var synced = 0
        for (item in batch) {
            val decryptedPayload = SecureCipher.decryptColumn(item.payloadJson)
            val request = decryptedPayload?.let { raw ->
                runCatching { gson.fromJson(raw, SaveScreeningRequest::class.java) }.getOrNull()
            }
            if (request == null) {
                // Payload rusak / kunci Keystore hilang — bersihkan agar antrean tidak macet.
                AppLogger.current.w("HomeRepo", "Payload pending_sync tidak valid, dihapus dari antrean")
                syncDao.delete(item.clientUuid)
                continue
            }
            try {
                val idempotentReq = request.copy(clientUuid = item.clientUuid)
                val saved = auth.authed { saveScreening(it, idempotentReq) }
                database.withTransaction {
                    syncDao.delete(item.clientUuid)
                    val existing = screeningDao.getByLocalId(item.clientUuid)
                    val nowMs = System.currentTimeMillis()
                    // Gunakan kunci kanonik "server_<id>" agar tidak menduplikasi baris saat GET /screenings berjalan.
                    if (existing != null && existing.localId != "server_${saved.id}") {
                        screeningDao.deleteByLocalId(existing.localId)
                    }
                    screeningDao.upsert(
                        ScreeningSessionEntity(
                            localId = "server_${saved.id}",
                            serverId = saved.id,
                            status = ScreeningSessionEntity.STATUS_FINAL,
                            syncStatus = ScreeningSessionEntity.SYNC_SYNCED,
                            complaintCategory = complaintLabel(request.complaintCategory),
                            triageCode = saved.result.triageCode,
                            triageName = saved.result.triage.name,
                            triageColor = saved.result.triage.colorHex,
                            isRedFlag = saved.result.hasRedFlag,
                            primarySuspectedCode = saved.result.primarySuspected?.code,
                            primarySuspectedName = saved.result.primarySuspected?.name,
                            kbVersion = saved.result.kbVersion,
                            draftPayloadJson = null,
                            detailJson = existing?.detailJson,
                            createdAtIso = existing?.createdAtIso ?: Instant.ofEpochMilli(nowMs).toString(),
                            updatedAtEpochMs = nowMs,
                            nextCheckAtIso = existing?.nextCheckAtIso,
                            activeShares = existing?.activeShares ?: 0,
                        )
                    )
                }
                synced++
            } catch (e: ApiException) {
                if (e.status == 401) throw e
                // REL-02: bedakan galat permanen (400/422) vs transien agar tidak menjadi poison pill.
                if (e.status == 400 || e.status == 422) {
                    AppLogger.current.w("HomeRepo", "Pending sync ditolak permanen HTTP ${e.status}")
                    syncDao.markPermanentFailure(item.clientUuid, e.message ?: "Data ditolak server (${e.status})")
                } else {
                    syncDao.recordFailure(item.clientUuid, e.message ?: "Gagal sinkronisasi")
                    if (e.isNetwork) break
                }
            }
        }
        return synced
    }

    /**
     * Memanggil GET /api/home; bila server mengembalikan 404 (belum implementasi T23),
     * otomatis fallback ke GET /api/auth/me + GET /api/screenings agar tetap berfungsi penuh.
     */
    private suspend fun fetchHomeAndUpdateCache(): Boolean {
        return try {
            val home = auth.authed { home(it) }
            home.profil?.let { auth.updateCachedUser(it) }

            val localKb = knowledgeBase.current()
            val kbNeedsSync = home.versiKb != null && (
                home.versiKb > localKb.version ||
                    (home.versiKb == localKb.version &&
                        !home.versiKbUpdatedAt.isNullOrBlank() &&
                        home.versiKbUpdatedAt != localKb.updatedAt)
                )
            val kbUpdated = if (kbNeedsSync) {
                onSyncKnowledgeBase() is SyncResult.Updated
            } else {
                false
            }
            val latestKb = knowledgeBase.current()
            val educationEntities = buildEducationEntities(latestKb.version, latestKb.diseases, home.edukasi)
            val notificationEntities = home.notifikasi?.items.orEmpty().map { it.toNotificationEntity() }
            val sessionEntity = home.sesiTerakhir?.toSessionEntity()

            database.withTransaction {
                sessionEntity?.let { latest ->
                    val existingDetail = latest.serverId?.let { screeningDao.getByServerId(it)?.detailJson }
                    screeningDao.upsert(latest.copy(detailJson = existingDetail))
                }
                if (notificationEntities.isNotEmpty()) notificationDao.upsertAll(notificationEntities)
                if (educationEntities.isNotEmpty()) educationDao.upsertAll(educationEntities)
            }
            kbUpdated
        } catch (e: ApiException) {
            if (e.status != 404) throw e
            fallbackFetchWithExistingEndpoints()
        }
    }

    /**
     * Fallback backward-compatible memakai endpoint server eksisting (GET /api/auth/me & GET /api/screenings).
     * Menjamin aplikasi tetap berjalan lancar sebelum PR T23 di screna-pwa digabung.
     */
    private suspend fun fallbackFetchWithExistingEndpoints(): Boolean {
        val profile = auth.authed { me(it) }
        auth.updateCachedUser(profile)

        val sessions = auth.authed { screenings(it) }
        val kbUpdated = onSyncKnowledgeBase() is SyncResult.Updated
        val latestKb = knowledgeBase.current()
        val educationEntities = latestKb.diseases.map { it.toEducationEntity(latestKb.version) }
        val sessionEntities = sessions.map { it.toSessionEntity() }

        database.withTransaction {
            val cachedDetails = screeningDao.getCachedDetails().associate { it.serverId to it.detailJson }
            val mergedSessions = sessionEntities.map { entity ->
                val detail = entity.serverId?.let { cachedDetails[it] }
                if (detail != null) entity.copy(detailJson = detail) else entity
            }
            if (sessions.isEmpty()) {
                screeningDao.deleteAllSynced()
            } else {
                val activeIds = sessions.map { it.id }
                if (activeIds.size <= 500) {
                    screeningDao.deleteSyncedNotIn(activeIds)
                } else {
                    val activeLocalIds = activeIds.mapTo(HashSet(activeIds.size)) { "server_$it" }
                    screeningDao.getSyncedLocalIds().forEach { localId ->
                        if (localId !in activeLocalIds) screeningDao.deleteByLocalId(localId)
                    }
                }
                screeningDao.upsertAll(mergedSessions)
            }
            if (educationEntities.isNotEmpty()) educationDao.upsertAll(educationEntities)
        }
        return kbUpdated
    }

    /**
     * Penggabungan edukasi server dan KB lokal dalam waktu O(N + M) menggunakan HashMap lookup O(1).
     */
    private fun buildEducationEntities(
        kbVersion: Int,
        kbDiseases: List<DiseaseInfo>,
        remoteItems: List<HomeEducationDto>?,
    ): List<EducationEntity> {
        if (remoteItems.isNullOrEmpty()) return kbDiseases.map { it.toEducationEntity(kbVersion) }
        val byCode = kbDiseases.associateBy { it.code }
        return remoteItems.map { remote ->
            val fallback = byCode[remote.code]
            EducationEntity(
                diseaseCode = remote.code,
                title = remote.judul ?: fallback?.name ?: remote.code,
                shortDescription = remote.ringkasan ?: fallback?.shortDescription.orEmpty(),
                triageRange = remote.triageRange ?: fallback?.triageRange.orEmpty(),
                doJson = gson.toJson(remote.doList ?: fallback?.educationDo.orEmpty()),
                avoidJson = gson.toJson(remote.avoidList ?: fallback?.educationAvoid.orEmpty()),
                seeDoctorJson = gson.toJson(remote.seeDoctorList ?: fallback?.educationSeeDoctor.orEmpty()),
                kbVersion = kbVersion,
            )
        }
    }

    // ------------------------------------------------------------ mappers

    private fun DiseaseInfo.toEducationEntity(kbVersion: Int) = EducationEntity(
        diseaseCode = code,
        title = name,
        shortDescription = shortDescription.orEmpty(),
        triageRange = triageRange.orEmpty(),
        doJson = gson.toJson(educationDo.orEmpty()),
        avoidJson = gson.toJson(educationAvoid.orEmpty()),
        seeDoctorJson = gson.toJson(educationSeeDoctor.orEmpty()),
        kbVersion = kbVersion,
    )

    private fun SessionSummaryDto.toSessionEntity(): ScreeningSessionEntity {
        val epoch = parseEpochMs(createdAt)
        return ScreeningSessionEntity(
            localId = "server_$id",
            serverId = id,
            status = ScreeningSessionEntity.STATUS_FINAL,
            syncStatus = ScreeningSessionEntity.SYNC_SYNCED,
            complaintCategory = keluhanUtama,
            triageCode = triageCode,
            triageName = triageName,
            triageColor = triageColor,
            isRedFlag = isRedFlag,
            primarySuspectedCode = dugaanUtama,
            primarySuspectedName = dugaanUtamaNama,
            kbVersion = kbVersion,
            draftPayloadJson = null,
            createdAtIso = createdAt,
            updatedAtEpochMs = epoch,
            nextCheckAtIso = nextCheckAt,
            activeShares = activeShares,
        )
    }

    private fun NotificationDto.toNotificationEntity(): NotificationEntity {
        val iso = createdAt ?: Instant.now().toString()
        return NotificationEntity(
            id = id,
            type = tipe ?: "SYSTEM",
            title = SecureCipher.encryptColumn(judul ?: "Pembaruan Screna"),
            message = SecureCipher.encryptColumn(pesan.orEmpty()),
            sessionId = sessionId,
            isRead = dibaca ?: false,
            createdAtIso = iso,
            createdAtEpochMs = parseEpochMs(iso),
        )
    }

    private fun ScreeningSessionEntity.toLastSessionSummary() = LastSessionSummary(
        localId = localId,
        serverId = serverId,
        createdAtIso = createdAtIso,
        complaintCategory = complaintCategory,
        triageCode = triageCode ?: "T3",
        triageName = triageName ?: "Perawatan Mandiri",
        triageColor = triageColor,
        isRedFlag = isRedFlag,
        primarySuspectedCode = primarySuspectedCode,
        primarySuspectedName = primarySuspectedName,
        isPendingSync = syncStatus == ScreeningSessionEntity.SYNC_PENDING,
    )

    private fun ScreeningSessionEntity.toScreeningDraft() = ScreeningDraft(
        localId = localId,
        complaintCategory = complaintCategory,
        updatedAtEpochMs = updatedAtEpochMs,
        payloadJson = SecureCipher.decryptColumn(draftPayloadJson),
    )

    private fun EducationEntity.toEducationItem() = EducationItem(
        diseaseCode = diseaseCode,
        title = title,
        shortDescription = shortDescription,
        triageRange = triageRange,
        doList = parseStringList(doJson),
        avoidList = parseStringList(avoidJson),
        seeDoctorList = parseStringList(seeDoctorJson),
        kbVersion = kbVersion,
    )

    private fun NotificationEntity.toNotificationItem() = NotificationItem(
        id = id,
        type = type,
        title = SecureCipher.decryptColumn(title) ?: "Pembaruan Screna",
        message = SecureCipher.decryptColumn(message).orEmpty(),
        sessionId = sessionId,
        isRead = isRead,
        createdAtIso = createdAtIso,
    )

    private fun parseStringList(raw: String): List<String> =
        runCatching { gson.fromJson<List<String>>(raw, stringListType) }.getOrNull().orEmpty()

    private fun parseEpochMs(iso: String): Long =
        runCatching { Instant.parse(iso).toEpochMilli() }.getOrElse { System.currentTimeMillis() }
}
