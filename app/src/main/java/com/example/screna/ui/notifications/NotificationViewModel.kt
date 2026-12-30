package com.example.screna.ui.notifications

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.screna.data.repository.HomeRepository
import com.example.screna.data.repository.NotificationItem
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class NotificationUiState(
    val items: List<NotificationItem> = emptyList(),
)

sealed interface NotificationEvent {
    data object Refresh : NotificationEvent
    data class ClickItem(val item: NotificationItem) : NotificationEvent
}

sealed interface NotificationEffect {
    data class OpenSessionDetail(val sessionId: Long) : NotificationEffect
    data object OpenScreening : NotificationEffect
}

class NotificationViewModel(private val homeRepository: HomeRepository) : ViewModel() {
    val uiState: StateFlow<NotificationUiState> = homeRepository.observeNotifications()
        .map { NotificationUiState(items = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationUiState())

    private val _effects = MutableSharedFlow<NotificationEffect>(extraBufferCapacity = 4)
    val effects: SharedFlow<NotificationEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            runCatching { homeRepository.refreshNotifications() }
        }
    }

    fun onEvent(event: NotificationEvent) {
        when (event) {
            NotificationEvent.Refresh -> {
                viewModelScope.launch { runCatching { homeRepository.refreshNotifications() } }
            }
            is NotificationEvent.ClickItem -> {
                viewModelScope.launch {
                    if (!event.item.isRead) homeRepository.markNotificationRead(event.item.id)
                    val sid = event.item.sessionId
                    if (sid != null && sid > 0) {
                        _effects.tryEmit(NotificationEffect.OpenSessionDetail(sid))
                    } else {
                        _effects.tryEmit(NotificationEffect.OpenScreening)
                    }
                }
            }
        }
    }
}
