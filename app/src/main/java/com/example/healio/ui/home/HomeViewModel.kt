package com.example.healio.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healio.data.NetworkMonitor
import com.example.healio.data.repository.HomeRepository
import com.example.healio.data.repository.HomeSnapshot
import com.example.healio.data.repository.HomeSyncOutcome
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class HomeUiState(
    val userName: String = "",
    val snapshot: HomeSnapshot = HomeSnapshot(),
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val syncError: String? = null,
    val showDraftDialog: Boolean = false,
    val showEmergencySheet: Boolean = false,
) {
    val firstName: String get() = userName.trim().substringBefore(' ').ifBlank { "Pasien" }
    val showSkeleton: Boolean get() = isInitialLoading && !snapshot.hasLocalData
}

sealed interface HomeEvent {
    data object Refresh : HomeEvent
    data object RetrySync : HomeEvent
    data object StartScreeningClick : HomeEvent
    data object ResumeDraft : HomeEvent
    data object StartNewDiscardDraft : HomeEvent
    data object DismissDraftDialog : HomeEvent
    data object OpenEmergencySheet : HomeEvent
    data object DismissEmergencySheet : HomeEvent
    data object OpenNotifications : HomeEvent
    data object OpenLastSession : HomeEvent
    data class OpenEducation(val diseaseCode: String) : HomeEvent
}

sealed interface HomeEffect {
    data object NavigateToConsent : HomeEffect
    data class NavigateToResumeDraft(val draftId: String) : HomeEffect
    data class NavigateToSessionDetail(val sessionId: Long) : HomeEffect
    data class NavigateToEducationDetail(val diseaseCode: String) : HomeEffect
    data object NavigateToNotifications : HomeEffect
}

/**
 * ViewModel S3 Beranda dengan pola Stale-While-Revalidate:
 * 1) Segera render dari Flow cache Room (atau skeleton bila cache kosong).
 * 2) Jalankan sinkronisasi pending queue + fetch GET /api/home di latar belakang.
 * 3) Kelola cek draf skrining, pull-to-refresh, retry, dan bottom sheet darurat 119.
 */
class HomeViewModel(
    initialUserName: String,
    private val homeRepository: HomeRepository,
    private val networkMonitor: NetworkMonitor,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState(userName = initialUserName))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<HomeEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<HomeEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            homeRepository.observeHomeSnapshot().collect { snap ->
                _uiState.update { state ->
                    state.copy(
                        snapshot = snap,
                        isInitialLoading = if (snap.hasLocalData) false else state.isInitialLoading,
                    )
                }
            }
        }
        viewModelScope.launch {
            homeRepository.seedEducationIfEmpty()
            syncInternal(isPullToRefresh = false)
        }
    }

    fun updateUserName(name: String) {
        if (name != _uiState.value.userName) {
            _uiState.update { it.copy(userName = name) }
        }
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.Refresh -> viewModelScope.launch { syncInternal(isPullToRefresh = true) }
            HomeEvent.RetrySync -> viewModelScope.launch { syncInternal(isPullToRefresh = true) }
            HomeEvent.StartScreeningClick -> handleStartScreening()
            HomeEvent.ResumeDraft -> handleResumeDraft()
            HomeEvent.StartNewDiscardDraft -> handleStartNewDiscardDraft()
            HomeEvent.DismissDraftDialog -> _uiState.update { it.copy(showDraftDialog = false) }
            HomeEvent.OpenEmergencySheet -> _uiState.update { it.copy(showEmergencySheet = true) }
            HomeEvent.DismissEmergencySheet -> _uiState.update { it.copy(showEmergencySheet = false) }
            HomeEvent.OpenNotifications -> _effects.tryEmit(HomeEffect.NavigateToNotifications)
            HomeEvent.OpenLastSession -> {
                val serverId = _uiState.value.snapshot.lastSession?.serverId
                if (serverId != null && serverId > 0) {
                    _effects.tryEmit(HomeEffect.NavigateToSessionDetail(serverId))
                }
            }
            is HomeEvent.OpenEducation -> {
                if (event.diseaseCode.isNotBlank()) {
                    _effects.tryEmit(HomeEffect.NavigateToEducationDetail(event.diseaseCode))
                }
            }
        }
    }

    private suspend fun syncInternal(isPullToRefresh: Boolean) {
        _uiState.update {
            it.copy(
                isRefreshing = isPullToRefresh,
                syncError = if (isPullToRefresh) null else it.syncError,
            )
        }
        val outcome = homeRepository.syncAndRefresh(isOnline = networkMonitor.isOnline())
        _uiState.update { state ->
            when (outcome) {
                is HomeSyncOutcome.Synced -> state.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    syncError = null,
                )
                is HomeSyncOutcome.OfflineOrError -> state.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    syncError = outcome.message,
                )
                HomeSyncOutcome.SessionExpired -> state.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    syncError = null,
                )
                HomeSyncOutcome.SkippedBusy -> state.copy(
                    isRefreshing = false,
                )
            }
        }
    }

    private fun handleStartScreening() {
        viewModelScope.launch {
            val draft = homeRepository.getActiveDraft()
            if (draft != null) {
                _uiState.update { it.copy(showDraftDialog = true) }
            } else {
                _effects.tryEmit(HomeEffect.NavigateToConsent)
            }
        }
    }

    private fun handleResumeDraft() {
        val draftId = _uiState.value.snapshot.activeDraft?.localId
        _uiState.update { it.copy(showDraftDialog = false) }
        if (draftId != null) {
            _effects.tryEmit(HomeEffect.NavigateToResumeDraft(draftId))
        } else {
            _effects.tryEmit(HomeEffect.NavigateToConsent)
        }
    }

    private fun handleStartNewDiscardDraft() {
        viewModelScope.launch {
            homeRepository.discardActiveDraft()
            _uiState.update { it.copy(showDraftDialog = false) }
            _effects.tryEmit(HomeEffect.NavigateToConsent)
        }
    }
}
