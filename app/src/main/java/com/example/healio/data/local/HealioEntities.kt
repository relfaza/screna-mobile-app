package com.example.healio.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Cache sesi skrining (FINAL) dan draf berjalan (DRAFT) di Room.
 *
 * Keamanan (MASVS-STORAGE-1): kolom PHI sensitif ([draftPayloadJson], [detailJson]) dienkripsi per kolom
 * menggunakan [com.example.healio.data.SecureCipher] (Android Keystore), sementara kolom metadata/indeks
 * dibiarkan terindeks agar query O(log N) tetap cepat.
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
    /** Payload JSON terenkripsi (enc:v1:...) khusus status DRAFT untuk resume instan O(1). */
    val draftPayloadJson: String?,
    /** Snapshot JSON detail hasil/jawaban terenkripsi (enc:v1:...) untuk detail offline (v2). */
    val detailJson: String? = null,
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
 * [payloadJson] dienkripsi per kolom lewat [com.example.healio.data.SecureCipher].
 * [failedPermanent] mencegah item poison-pill (HTTP 400/422) mengulang tanpa batas (REL-02).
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
    val failedPermanent: Boolean = false,
)

/**
 * Cache notifikasi pasien (catatan ahli pakar & pengingat cek ulang).
 * [title] & [message] dienkripsi per kolom lewat [com.example.healio.data.SecureCipher].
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
 * Cache edukasi non-farmakologis 5 gangguan pencernaan (P01–P05), bersifat publik & siap offline.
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
