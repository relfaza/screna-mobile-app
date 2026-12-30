package com.example.screna.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Implementasi Fake in-memory untuk unit test ViewModel dan Compose Preview (T12).
 * Seluruh operasi berjalan O(1) atau O(N) kecil tanpa I/O atau ketergantungan Android.
 */
class FakeHomeRepository(
    initialSnapshot: HomeSnapshot = HomeSnapshot(),
    initialNotifications: List<NotificationItem> = emptyList(),
) : HomeRepository {

    private val _snapshot = MutableStateFlow(initialSnapshot)
    private val _notifications = MutableStateFlow(initialNotifications)

    var nextSyncOutcome: HomeSyncOutcome = HomeSyncOutcome.Synced()
    var syncCallCount: Int = 0
        private set
    var discardDraftCallCount: Int = 0
        private set
    var markedReadIds = mutableListOf<Long>()
        private set

    fun emitSnapshot(snapshot: HomeSnapshot) {
        _snapshot.value = snapshot
    }

    fun emitNotifications(items: List<NotificationItem>) {
        _notifications.value = items
        _snapshot.update { it.copy(unreadNotifCount = items.count { n -> !n.isRead }) }
    }

    override fun observeHomeSnapshot(): Flow<HomeSnapshot> = _snapshot.asStateFlow()

    override fun observeEducationList(): Flow<List<EducationItem>> =
        _snapshot.map { it.educationItems }

    override fun observeEducationByCode(diseaseCode: String): Flow<EducationItem?> =
        _snapshot.map { snap -> snap.educationItems.firstOrNull { it.diseaseCode == diseaseCode } }

    override fun observeNotifications(): Flow<List<NotificationItem>> = _notifications.asStateFlow()

    override suspend fun seedEducationIfEmpty() = Unit

    override suspend fun refreshEducationFromKnowledgeBase() = Unit

    override suspend fun refreshNotifications() = Unit

    override suspend fun syncAndRefresh(isOnline: Boolean): HomeSyncOutcome {
        syncCallCount++
        if (!isOnline) {
            return HomeSyncOutcome.OfflineOrError("Offline, menampilkan data tersimpan.")
        }
        return nextSyncOutcome
    }

    override suspend fun getActiveDraft(): ScreeningDraft? = _snapshot.value.activeDraft

    override suspend fun saveDraft(draft: ScreeningDraft) {
        _snapshot.update { it.copy(activeDraft = draft, hasLocalData = true) }
    }

    override suspend fun discardActiveDraft() {
        discardDraftCallCount++
        _snapshot.update { it.copy(activeDraft = null) }
    }

    override suspend fun markNotificationRead(id: Long) {
        markedReadIds.add(id)
        _notifications.update { list -> list.map { if (it.id == id) it.copy(isRead = true) else it } }
        _snapshot.update { snap ->
            snap.copy(unreadNotifCount = _notifications.value.count { !it.isRead })
        }
    }
}
