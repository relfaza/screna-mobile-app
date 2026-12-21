package com.example.healio.ui.history

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healio.data.NetworkMonitor
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.SessionDetailDto
import com.example.healio.data.repository.HistoryRepository
import com.example.healio.data.repository.HistorySessionItem
import com.example.healio.data.repository.HistorySyncResult
import com.example.healio.domain.model.KnowledgeBase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TriageFilter(val code: String?, val label: String) {
    ALL(null, "Semua"),
    T1("T1", "IGD"),
    T2("T2", "Konsultasi Dokter"),
    T3("T3", "Rawat Mandiri"),
}

enum class PeriodFilter(val days: Int?, val label: String) {
    ALL(null, "Semua waktu"),
    DAYS_7(7, "7 hari"),
    DAYS_30(30, "30 hari"),
}

@Immutable
data class HistoryListUiState(
    val items: List<HistorySessionItem> = emptyList(),
    val totalMatchedCount: Int = 0,
    val totalCachedCount: Int = 0,
    val hasMore: Boolean = false,
    val triageFilter: TriageFilter = TriageFilter.ALL,
    val periodFilter: PeriodFilter = PeriodFilter.ALL,
    val isRefreshing: Boolean = false,
    val isInitialLoading: Boolean = true,
    val syncBanner: String? = null,
)

sealed interface HistoryListEvent {
    data object Refresh : HistoryListEvent
    data class SelectTriage(val filter: TriageFilter) : HistoryListEvent
    data class SelectPeriod(val filter: PeriodFilter) : HistoryListEvent
    data object LoadMore : HistoryListEvent
}

/**
 * ViewModel S7 Linimasa Riwayat:
 * - Offline-first dari cache Room + sinkronisasi latar belakang GET /api/screenings.
 * - Single-pass filter O(N) untuk triase & periode + pagination (PAGE_SIZE = 15) di Dispatchers.Default.
 */
class HistoryListViewModel(
    private val repository: HistoryRepository,
    private val networkMonitor: NetworkMonitor,
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val triageFilterFlow = MutableStateFlow(TriageFilter.ALL)
    private val periodFilterFlow = MutableStateFlow(PeriodFilter.ALL)
    private val limitFlow = MutableStateFlow(PAGE_SIZE)
    private val syncStateFlow = MutableStateFlow(SyncUiFlags())

    private data class SyncUiFlags(
        val isInitialLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val syncBanner: String? = null,
    )

    private val _uiState = MutableStateFlow(HistoryListUiState())
    val uiState: StateFlow<HistoryListUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.observeHistory(),
                triageFilterFlow,
                periodFilterFlow,
                limitFlow,
                syncStateFlow,
            ) { all, triage, period, limit, sync ->
                val cutoffMs = period.days?.let { clockEpochMs() - it * DAY_MS }
                val matched = all.filter { item ->
                    val matchTriage = triage.code == null || item.triageCode == triage.code
                    val matchPeriod = cutoffMs == null || item.updatedAtEpochMs >= cutoffMs
                    matchTriage && matchPeriod
                }
                val page = matched.take(limit)
                HistoryListUiState(
                    items = page,
                    totalMatchedCount = matched.size,
                    totalCachedCount = all.size,
                    hasMore = matched.size > page.size,
                    triageFilter = triage,
                    periodFilter = period,
                    isRefreshing = sync.isRefreshing,
                    isInitialLoading = sync.isInitialLoading && all.isEmpty(),
                    syncBanner = sync.syncBanner,
                )
            }
                .flowOn(computationDispatcher)
                .collect { _uiState.value = it }
        }
        viewModelScope.launch { syncInternal(isPull = false) }
    }

    fun onEvent(event: HistoryListEvent) {
        when (event) {
            HistoryListEvent.Refresh -> viewModelScope.launch { syncInternal(isPull = true) }
            is HistoryListEvent.SelectTriage -> {
                triageFilterFlow.value = event.filter
                limitFlow.value = PAGE_SIZE
            }
            is HistoryListEvent.SelectPeriod -> {
                periodFilterFlow.value = event.filter
                limitFlow.value = PAGE_SIZE
            }
            HistoryListEvent.LoadMore -> limitFlow.update { it + PAGE_SIZE }
        }
    }

    private suspend fun syncInternal(isPull: Boolean) {
        syncStateFlow.update {
            it.copy(
                isRefreshing = isPull,
                syncBanner = if (isPull) null else it.syncBanner,
            )
        }
        val result = repository.syncHistory(isOnline = networkMonitor.isOnline())
        syncStateFlow.update {
            when (result) {
                HistorySyncResult.Synced -> it.copy(isInitialLoading = false, isRefreshing = false, syncBanner = null)
                is HistorySyncResult.OfflineOrError -> it.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    syncBanner = result.message,
                )
                HistorySyncResult.SkippedBusy -> it.copy(isRefreshing = false)
            }
        }
    }

    companion object {
        const val PAGE_SIZE = 15
        private const val DAY_MS = 86_400_000L
    }
}

// -------------------------------------------------------------------- Detail Sesi (S7)

@Immutable
data class HistoryDetailUiState(
    val isLoading: Boolean = true,
    val detail: SessionDetailDto? = null,
    val kb: KnowledgeBase? = null,
    val error: String? = null,
    val isForbidden: Boolean = false,
    val isOfflineCache: Boolean = false,
    val isLocalPending: Boolean = false,
    val offlineBanner: String? = null,
    val actionMessage: String? = null,
    val isBusyAction: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val pendingRevokeShareId: Long? = null,
)

sealed interface HistoryDetailEvent {
    data object Reload : HistoryDetailEvent
    data object RequestDelete : HistoryDetailEvent
    data object DismissDelete : HistoryDetailEvent
    data object ConfirmDelete : HistoryDetailEvent
    data class RequestRevoke(val shareId: Long) : HistoryDetailEvent
    data object DismissRevoke : HistoryDetailEvent
    data object ConfirmRevoke : HistoryDetailEvent
    data class SetActionMessage(val message: String) : HistoryDetailEvent
}

sealed interface HistoryDetailEffect {
    data object Deleted : HistoryDetailEffect
}

class HistoryDetailViewModel(
    private val sessionId: Long,
    private val repository: HistoryRepository,
    private val localId: String? = null,
    private val loadKnowledgeBase: suspend () -> KnowledgeBase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryDetailUiState())
    val uiState: StateFlow<HistoryDetailUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<HistoryDetailEffect>(extraBufferCapacity = 2)
    val effects: SharedFlow<HistoryDetailEffect> = _effects.asSharedFlow()

    init {
        reload()
    }

    fun onEvent(event: HistoryDetailEvent) {
        when (event) {
            HistoryDetailEvent.Reload -> reload()
            HistoryDetailEvent.RequestDelete -> _uiState.update { it.copy(showDeleteDialog = true) }
            HistoryDetailEvent.DismissDelete -> _uiState.update { it.copy(showDeleteDialog = false) }
            HistoryDetailEvent.ConfirmDelete -> deleteSession()
            is HistoryDetailEvent.RequestRevoke -> _uiState.update { it.copy(pendingRevokeShareId = event.shareId) }
            HistoryDetailEvent.DismissRevoke -> _uiState.update { it.copy(pendingRevokeShareId = null) }
            HistoryDetailEvent.ConfirmRevoke -> revokeShare()
            is HistoryDetailEvent.SetActionMessage -> _uiState.update { it.copy(actionMessage = event.message) }
        }
    }

    private fun reload() {
        viewModelScope.launch {
            val hadData = _uiState.value.detail != null
            if (!hadData) _uiState.update { it.copy(isLoading = true, error = null, isForbidden = false) }
            val kb = runCatching { loadKnowledgeBase() }.getOrNull()

            // Mode sesi lokal PENDING (belum tersinkron ke server) — tetap bisa dilihat & ekspor PDF offline.
            if (sessionId <= 0L && !localId.isNullOrBlank()) {
                val localDetail = runCatching { repository.getLocalSessionDetail(localId) }.getOrNull()
                if (localDetail != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            detail = localDetail,
                            kb = kb ?: it.kb,
                            error = null,
                            isForbidden = false,
                            isOfflineCache = true,
                            isLocalPending = true,
                            offlineBanner = "Sesi ini masih tersimpan lokal (menunggu sinkronisasi server). " +
                                "Anda tetap dapat meninjau hasil & mengunduh PDF secara offline.",
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            kb = kb ?: it.kb,
                            error = "Salinan lokal detail sesi belum tersedia. Sinkronkan riwayat saat online.",
                            isLocalPending = true,
                        )
                    }
                }
                return@launch
            }

            try {
                val detail = repository.getSessionDetail(sessionId)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        detail = detail,
                        kb = kb ?: it.kb,
                        error = null,
                        isForbidden = false,
                        isOfflineCache = false,
                        isLocalPending = false,
                        offlineBanner = null,
                    )
                }
            } catch (e: ApiException) {
                // FUNC-05: fallback ke cache terenkripsi di Room saat offline / server bermasalah (kecuali 403 RBAC).
                val cached = if (e.status != 403 && (e.isNetwork || (e.status != null && e.status >= 500))) {
                    runCatching { repository.getCachedSessionDetail(sessionId) }.getOrNull()
                } else {
                    null
                }
                if (cached != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            detail = cached,
                            kb = kb ?: it.kb,
                            error = null,
                            isForbidden = false,
                            isOfflineCache = true,
                            isLocalPending = false,
                            offlineBanner = "Mode offline: menampilkan salinan tersimpan di perangkat. " +
                                "Unduh PDF tetap tersedia; berbagi & hapus memerlukan koneksi internet.",
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            kb = kb ?: it.kb,
                            error = e.message ?: "Detail riwayat tidak dapat dimuat.",
                            isForbidden = e.status == 403,
                        )
                    }
                }
            }
        }
    }

    private fun revokeShare() {
        val shareId = _uiState.value.pendingRevokeShareId ?: return
        _uiState.update { it.copy(isBusyAction = true, actionMessage = null) }
        viewModelScope.launch {
            try {
                repository.revokeShare(shareId)
                _uiState.update {
                    it.copy(
                        isBusyAction = false,
                        pendingRevokeShareId = null,
                        actionMessage = "Akses dokter berhasil dicabut seketika.",
                    )
                }
                reload()
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        isBusyAction = false,
                        pendingRevokeShareId = null,
                        actionMessage = e.message ?: "Gagal mencabut akses dokter.",
                    )
                }
            }
        }
    }

    private fun deleteSession() {
        _uiState.update { it.copy(showDeleteDialog = false, isBusyAction = true, actionMessage = null) }
        viewModelScope.launch {
            try {
                repository.deleteSession(sessionId)
                _effects.tryEmit(HistoryDetailEffect.Deleted)
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        isBusyAction = false,
                        actionMessage = e.message ?: "Gagal menghapus riwayat skrining.",
                    )
                }
            }
        }
    }
}
