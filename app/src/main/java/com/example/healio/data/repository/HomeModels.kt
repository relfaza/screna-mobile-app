package com.example.healio.data.repository

import androidx.compose.runtime.Immutable

/**
 * Snapshot reaktif Beranda (S3) dari cache lokal Room (Stale-While-Revalidate).
 * Ditandai [@Immutable] agar Jetpack Compose dapat melewati recomposition yang tidak perlu.
 */
@Immutable
data class HomeSnapshot(
    val lastSession: LastSessionSummary? = null,
    val activeDraft: ScreeningDraft? = null,
    val educationItems: List<EducationItem> = emptyList(),
    val unreadNotifCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val hasLocalData: Boolean = false,
)

@Immutable
data class LastSessionSummary(
    val localId: String,
    val serverId: Long?,
    val createdAtIso: String,
    val complaintCategory: String,
    val triageCode: String,
    val triageName: String,
    val triageColor: String?,
    val isRedFlag: Boolean,
    val primarySuspectedCode: String?,
    val primarySuspectedName: String?,
    val isPendingSync: Boolean,
)

@Immutable
data class ScreeningDraft(
    val localId: String,
    val complaintCategory: String,
    val updatedAtEpochMs: Long,
    val payloadJson: String?,
)

@Immutable
data class EducationItem(
    val diseaseCode: String,
    val title: String,
    val shortDescription: String,
    val triageRange: String,
    val doList: List<String>,
    val avoidList: List<String>,
    val seeDoctorList: List<String>,
    val kbVersion: Int,
)

@Immutable
data class NotificationItem(
    val id: Long,
    /** DOCTOR_NOTE | REMINDER | SYSTEM */
    val type: String,
    val title: String,
    val message: String,
    val sessionId: Long?,
    val isRead: Boolean,
    val createdAtIso: String,
)

sealed interface HomeSyncOutcome {
    data class Synced(val syncedPendingCount: Int = 0, val kbUpdated: Boolean = false) : HomeSyncOutcome
    data class OfflineOrError(val message: String) : HomeSyncOutcome
    data object SessionExpired : HomeSyncOutcome
    data object SkippedBusy : HomeSyncOutcome
}
