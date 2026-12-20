package com.example.healio.data.repository

import androidx.compose.runtime.Immutable
import com.example.healio.data.ScreeningRepository
import com.example.healio.data.local.ScreeningDao
import com.example.healio.data.local.ScreeningSessionEntity
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.DoctorDto
import com.example.healio.data.remote.SessionDetailDto
import com.example.healio.data.remote.ShareInfoDto
import com.example.healio.data.remote.ShareOptionsDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

/**
 * Item linimasa Riwayat S7 berbasis cache Room (offline-ready + status pending sync).
 */
@Immutable
data class HistorySessionItem(
    val localId: String,
    val serverId: Long?,
    val createdAtIso: String,
    val updatedAtEpochMs: Long,
    val complaintCategory: String,
    val triageCode: String,
    val triageName: String,
    val isRedFlag: Boolean,
    val primarySuspectedName: String?,
    val kbVersion: Int,
    val nextCheckAtIso: String?,
    val activeShares: Int,
    val isPendingSync: Boolean,
)

sealed interface HistorySyncResult {
    data object Synced : HistorySyncResult
    data class OfflineOrError(val message: String) : HistorySyncResult
    data object SkippedBusy : HistorySyncResult
}

/**
 * Kontrak data untuk S7 Riwayat & Detail Sesi serta S8 Wizard Berbagi ke Dokter (UU PDP).
 */
interface HistoryRepository {
    fun observeHistory(): Flow<List<HistorySessionItem>>
    suspend fun syncHistory(isOnline: Boolean): HistorySyncResult
    suspend fun getSessionDetail(serverId: Long): SessionDetailDto
    suspend fun deleteSession(serverId: Long)
    suspend fun getVerifiedDoctors(): List<DoctorDto>
    suspend fun createShare(
        sessionId: Long,
        doctorId: Long?,
        options: ShareOptionsDto,
        days: Int,
    ): ShareInfoDto
    suspend fun revokeShare(shareId: Long): ShareInfoDto
    suspend fun syncPendingBeforeShare(isOnline: Boolean): Boolean
}

class OfflineFirstHistoryRepository(
    private val screeningDao: ScreeningDao,
    private val screeningRepository: ScreeningRepository,
    private val homeRepository: HomeRepository,
) : HistoryRepository {

    private val syncMutex = Mutex()

    override fun observeHistory(): Flow<List<HistorySessionItem>> =
        screeningDao.observeFinalSessions()
            .map { list -> list.map { it.toHistoryItem() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.IO)

    override suspend fun syncHistory(isOnline: Boolean): HistorySyncResult = withContext(Dispatchers.IO) {
        if (!isOnline) {
            return@withContext HistorySyncResult.OfflineOrError(
                "Mode offline: menampilkan riwayat tersimpan di perangkat."
            )
        }
        if (!syncMutex.tryLock()) return@withContext HistorySyncResult.SkippedBusy
        try {
            // Pastikan antrean pending_sync terkirim dulu sebelum memuat daftar terbaru server.
            homeRepository.syncAndRefresh(isOnline = true)
            screeningRepository.history()
            HistorySyncResult.Synced
        } catch (e: ApiException) {
            HistorySyncResult.OfflineOrError(
                e.message ?: "Gagal memperbarui riwayat dari server. Menampilkan data tersimpan."
            )
        } catch (_: Exception) {
            HistorySyncResult.OfflineOrError("Gagal memperbarui riwayat dari server.")
        } finally {
            syncMutex.unlock()
        }
    }

    override suspend fun getSessionDetail(serverId: Long): SessionDetailDto = withContext(Dispatchers.IO) {
        try {
            screeningRepository.detail(serverId)
        } catch (e: ApiException) {
            // TC14 RBAC: beri pesan eksplisit saat akses ke sesi pengguna lain ditolak (403).
            if (e.status == 403) {
                throw ApiException(403, "Akses ditolak (HTTP 403). Anda tidak memiliki izin membuka riwayat pasien lain.")
            }
            throw e
        }
    }

    override suspend fun deleteSession(serverId: Long) = withContext(Dispatchers.IO) {
        screeningRepository.delete(serverId)
    }

    override suspend fun getVerifiedDoctors(): List<DoctorDto> = withContext(Dispatchers.IO) {
        screeningRepository.doctors()
    }

    override suspend fun createShare(
        sessionId: Long,
        doctorId: Long?,
        options: ShareOptionsDto,
        days: Int,
    ): ShareInfoDto = withContext(Dispatchers.IO) {
        screeningRepository.share(sessionId, doctorId, options, days)
    }

    override suspend fun revokeShare(shareId: Long): ShareInfoDto = withContext(Dispatchers.IO) {
        screeningRepository.revokeShare(shareId)
    }

    override suspend fun syncPendingBeforeShare(isOnline: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!isOnline) return@withContext false
        homeRepository.syncAndRefresh(isOnline = true) is HomeSyncOutcome.Synced
    }

    private fun ScreeningSessionEntity.toHistoryItem() = HistorySessionItem(
        localId = localId,
        serverId = serverId,
        createdAtIso = createdAtIso,
        updatedAtEpochMs = updatedAtEpochMs,
        complaintCategory = complaintCategory,
        triageCode = triageCode ?: "T3",
        triageName = triageName ?: "Perawatan Mandiri",
        isRedFlag = isRedFlag,
        primarySuspectedName = primarySuspectedName,
        kbVersion = kbVersion,
        nextCheckAtIso = nextCheckAtIso,
        activeShares = activeShares,
        isPendingSync = syncStatus == ScreeningSessionEntity.SYNC_PENDING,
    )
}

/** Implementasi Fake in-memory untuk unit test S7 Riwayat & S8 Wizard Berbagi (T12). */
class FakeHistoryRepository(
    initialItems: List<HistorySessionItem> = emptyList(),
    private val doctorsList: List<DoctorDto> = emptyList(),
    var detailProvider: (Long) -> SessionDetailDto = { throw ApiException(404, "Tidak ditemukan") },
) : HistoryRepository {

    private val _items = MutableStateFlow(initialItems)
    var syncCalls = 0
        private set
    var deleteCalls = mutableListOf<Long>()
        private set
    var revokeCalls = mutableListOf<Long>()
        private set
    var lastShareArgs: Triple<Long, Long?, Int>? = null
        private set
    var nextSyncResult: HistorySyncResult = HistorySyncResult.Synced
    var nextCreatedShare: ShareInfoDto? = null
    var failCreateShare: ApiException? = null

    fun emitItems(items: List<HistorySessionItem>) {
        _items.value = items
    }

    override fun observeHistory(): Flow<List<HistorySessionItem>> = _items.asStateFlow()

    override suspend fun syncHistory(isOnline: Boolean): HistorySyncResult {
        syncCalls++
        return if (!isOnline) HistorySyncResult.OfflineOrError("Offline") else nextSyncResult
    }

    override suspend fun getSessionDetail(serverId: Long): SessionDetailDto = detailProvider(serverId)

    override suspend fun deleteSession(serverId: Long) {
        deleteCalls.add(serverId)
        _items.value = _items.value.filterNot { it.serverId == serverId }
    }

    override suspend fun getVerifiedDoctors(): List<DoctorDto> = doctorsList

    override suspend fun createShare(
        sessionId: Long,
        doctorId: Long?,
        options: ShareOptionsDto,
        days: Int,
    ): ShareInfoDto {
        failCreateShare?.let { throw it }
        lastShareArgs = Triple(sessionId, doctorId, days)
        return nextCreatedShare ?: ShareInfoDto(
            id = 1L,
            sessionId = sessionId,
            token = "HLO-TEST-256BIT",
            status = "AKTIF",
            doctorId = doctorId,
            doctorName = doctorsList.firstOrNull { it.id == doctorId }?.nama,
            options = options,
            durasiHari = days,
            createdAt = "2026-12-20T09:00:00Z",
            expiresAt = "2026-12-23T09:00:00Z",
            revokedAt = null,
            lastOpenedAt = null,
            openCount = 0,
            doctorNote = null,
            doctorNoteAt = null,
        )
    }

    override suspend fun revokeShare(shareId: Long): ShareInfoDto {
        revokeCalls.add(shareId)
        return ShareInfoDto(
            id = shareId,
            sessionId = 1L,
            token = "HLO-TEST-256BIT",
            status = "DICABUT",
            doctorId = null,
            doctorName = null,
            options = ShareOptionsDto(true, true, true),
            durasiHari = 3,
            createdAt = "2026-12-20T09:00:00Z",
            expiresAt = "2026-12-23T09:00:00Z",
            revokedAt = "2026-12-20T09:05:00Z",
            lastOpenedAt = null,
            openCount = 0,
            doctorNote = null,
            doctorNoteAt = null,
        )
    }

    override suspend fun syncPendingBeforeShare(isOnline: Boolean): Boolean = isOnline
}
