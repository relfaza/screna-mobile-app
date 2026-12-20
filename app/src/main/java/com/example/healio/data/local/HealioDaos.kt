package com.example.healio.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Proyeksi ringan untuk mempertahankan cache detail offline saat daftar riwayat disegarkan. */
data class CachedDetailRef(
    val serverId: Long,
    val detailJson: String,
)

@Dao
interface ScreeningDao {
    @Query(
        "SELECT * FROM screening_session " +
            "WHERE status = 'FINAL' " +
            "ORDER BY updatedAtEpochMs DESC LIMIT 1"
    )
    fun observeLatestFinal(): Flow<ScreeningSessionEntity?>

    @Query(
        "SELECT * FROM screening_session " +
            "WHERE status = 'DRAFT' " +
            "ORDER BY updatedAtEpochMs DESC LIMIT 1"
    )
    fun observeActiveDraft(): Flow<ScreeningSessionEntity?>

    @Query(
        "SELECT * FROM screening_session " +
            "WHERE status = 'DRAFT' " +
            "ORDER BY updatedAtEpochMs DESC LIMIT 1"
    )
    suspend fun getActiveDraft(): ScreeningSessionEntity?

    @Query("SELECT * FROM screening_session WHERE localId = :localId LIMIT 1")
    suspend fun getByLocalId(localId: String): ScreeningSessionEntity?

    @Query("SELECT * FROM screening_session WHERE serverId = :serverId LIMIT 1")
    suspend fun getByServerId(serverId: Long): ScreeningSessionEntity?

    @Query(
        "SELECT * FROM screening_session " +
            "WHERE status = 'FINAL' " +
            "ORDER BY updatedAtEpochMs DESC"
    )
    fun observeFinalSessions(): Flow<List<ScreeningSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: ScreeningSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sessions: List<ScreeningSessionEntity>)

    @Query("UPDATE screening_session SET detailJson = :encryptedDetailJson WHERE serverId = :serverId")
    suspend fun updateDetailJson(serverId: Long, encryptedDetailJson: String)

    @Query("SELECT serverId, detailJson FROM screening_session WHERE serverId IS NOT NULL AND detailJson IS NOT NULL")
    suspend fun getCachedDetails(): List<CachedDetailRef>

    @Query("SELECT localId FROM screening_session WHERE status = 'FINAL' AND syncStatus = 'SYNCED'")
    suspend fun getSyncedLocalIds(): List<String>

    @Query("DELETE FROM screening_session WHERE status = 'DRAFT'")
    suspend fun deleteDrafts()

    @Query("DELETE FROM screening_session WHERE localId = :localId")
    suspend fun deleteByLocalId(localId: String)

    @Query("DELETE FROM screening_session WHERE serverId = :serverId")
    suspend fun deleteByServerId(serverId: Long)

    @Query(
        "DELETE FROM screening_session " +
            "WHERE status = 'FINAL' AND syncStatus = 'SYNCED' " +
            "AND (serverId IS NULL OR serverId NOT IN (:activeServerIds))"
    )
    suspend fun deleteSyncedNotIn(activeServerIds: List<Long>)

    @Query("DELETE FROM screening_session WHERE status = 'FINAL' AND syncStatus = 'SYNCED'")
    suspend fun deleteAllSynced()

    @Query("DELETE FROM screening_session")
    suspend fun clearAll()
}

@Dao
interface SyncDao {
    /**
     * Ambil batch tertua yang masih layak retry secara FIFO (O(log N + K)).
     * Mengecualikan item gagal permanen atau yang melampaui [maxRetries] (mencegah poison pill).
     */
    @Query(
        "SELECT * FROM pending_sync " +
            "WHERE failedPermanent = 0 AND retryCount < :maxRetries " +
            "ORDER BY createdAtEpochMs ASC LIMIT :limit"
    )
    suspend fun getPendingBatch(limit: Int = 20, maxRetries: Int = 5): List<PendingSyncEntity>

    @Query("SELECT COUNT(*) FROM pending_sync WHERE failedPermanent = 0")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: PendingSyncEntity)

    @Query(
        "UPDATE pending_sync " +
            "SET retryCount = retryCount + 1, lastError = :error " +
            "WHERE clientUuid = :clientUuid"
    )
    suspend fun recordFailure(clientUuid: String, error: String)

    @Query(
        "UPDATE pending_sync " +
            "SET failedPermanent = 1, lastError = :error " +
            "WHERE clientUuid = :clientUuid"
    )
    suspend fun markPermanentFailure(clientUuid: String, error: String)

    @Query("DELETE FROM pending_sync WHERE clientUuid = :clientUuid")
    suspend fun delete(clientUuid: String)

    @Query("DELETE FROM pending_sync")
    suspend fun clearAll()
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notification ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notification WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<NotificationEntity>)

    @Query("UPDATE notification SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("DELETE FROM notification")
    suspend fun clearAll()
}

@Dao
interface EducationDao {
    @Query("SELECT * FROM education_cache ORDER BY diseaseCode ASC")
    fun observeAll(): Flow<List<EducationEntity>>

    @Query("SELECT * FROM education_cache WHERE diseaseCode = :diseaseCode LIMIT 1")
    fun observeByCode(diseaseCode: String): Flow<EducationEntity?>

    @Query("SELECT COUNT(*) FROM education_cache")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<EducationEntity>)
}
