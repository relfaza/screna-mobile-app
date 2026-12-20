package com.example.healio.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Cache sesi skrining (FINAL) dan draf berjalan (DRAFT) di Room.
 *
 * Indeks komposit:
 * - (status, updatedAtEpochMs): pencarian sesi terakhir & draf aktif O(log N) dengan LIMIT 1.
 * - (serverId) UNIQUE: upsert dari server O(log N) tanpa duplikasi.
 * - (syncStatus, updatedAtEpochMs): pembacaan sesi pending sinkronisasi O(log N).
 */
@Entity(
    tableName = "screening_session",
    indices = [
        Index(value = ["status", "updatedAtEpochMs"]),
        Index(value = ["serverId"], unique = true),
        Index(value = ["syncStatus", "updatedAtEpochMs"]),
    ],
)
data class ScreeningSessionEntity(
    @PrimaryKey val localId: String,
    val serverId: Long?,
    /** DRAFT | FINAL */
    val status: String,
    /** DRAFT | PENDING | SYNCED */
    val syncStatus: String,
    val complaintCategory: String,
    val triageCode: String?,
    val triageName: String?,
    val triageColor: String?,
    val isRedFlag: Boolean,
    val primarySuspectedCode: String?,
    val primarySuspectedName: String?,
    val kbVersion: Int,
    /** Payload JSON ringkas khusus status DRAFT untuk resume instan O(1). */
    val draftPayloadJson: String?,
    val createdAtIso: String,
    val updatedAtEpochMs: Long,
    val nextCheckAtIso: String?,
    val activeShares: Int,
) {
    companion object {
        const val STATUS_DRAFT = "DRAFT"
        const val STATUS_FINAL = "FINAL"

        const val SYNC_DRAFT = "DRAFT"
        const val SYNC_PENDING = "PENDING"
        const val SYNC_SYNCED = "SYNCED"
    }
}

/**
 * Antrean sinkronisasi sesi skrining offline.
 * Menggunakan [clientUuid] sebagai idempotency key sehingga retry tidak menggandakan data server.
 * Indeks pada [createdAtEpochMs] menjamin pembacaan FIFO O(log N + K).
 */
@Entity(
    tableName = "pending_sync",
    indices = [Index(value = ["createdAtEpochMs"])],
)
data class PendingSyncEntity(
    @PrimaryKey val clientUuid: String,
    val payloadJson: String,
    val createdAtEpochMs: Long,
    val retryCount: Int = 0,
    val lastError: String? = null,
)

/**
 * Cache notifikasi pasien (catatan ahli pakar & pengingat cek ulang).
 * Indeks [isRead] mempercepat hitung badge belum dibaca; [createdAtEpochMs] untuk urutan terbaru.
 */
@Entity(
    tableName = "notification",
    indices = [
        Index(value = ["isRead"]),
        Index(value = ["createdAtEpochMs"]),
    ],
)
data class NotificationEntity(
    @PrimaryKey val id: Long,
    /** DOCTOR_NOTE | REMINDER | SYSTEM */
    val type: String,
    val title: String,
    val message: String,
    val sessionId: Long?,
    val isRead: Boolean,
    val createdAtIso: String,
    val createdAtEpochMs: Long,
)

/**
 * Cache edukasi non-farmakologis 5 gangguan pencernaan (P01–P05), siap offline.
 * Primary key [diseaseCode] memberi akses detail O(log N) / konstan (N = 5).
 */
@Entity(tableName = "education_cache")
data class EducationEntity(
    @PrimaryKey val diseaseCode: String,
    val title: String,
    val shortDescription: String,
    val triageRange: String,
    val doJson: String,
    val avoidJson: String,
    val seeDoctorJson: String,
    val kbVersion: Int,
)
