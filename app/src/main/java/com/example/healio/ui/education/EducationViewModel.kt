package com.example.healio.ui.education

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healio.data.repository.EducationItem
import com.example.healio.data.repository.HomeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class EducationListUiState(
    val query: String = "",
    val selectedCode: String? = null,
    val allItems: List<EducationItem> = emptyList(),
    val filteredItems: List<EducationItem> = emptyList(),
)

sealed interface EducationEvent {
    data class QueryChanged(val query: String) : EducationEvent
    data class FilterSelected(val code: String?) : EducationEvent
}

/** ViewModel Tab Edukasi (F-9): memuat materi dari cache Room (offline-ready) dengan filter reaktif. */
class EducationViewModel(private val homeRepository: HomeRepository) : ViewModel() {
    private val queryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<EducationListUiState> = combine(
        homeRepository.observeEducationList(),
        queryFlow,
        filterFlow,
    ) { items, query, selected ->
        val normalized = query.trim().lowercase()
        val filtered = items.filter { item ->
            val matchCode = selected == null || item.diseaseCode == selected
            val matchQuery = normalized.isEmpty() ||
                item.title.lowercase().contains(normalized) ||
                item.shortDescription.lowercase().contains(normalized) ||
                item.diseaseCode.lowercase().contains(normalized)
            matchCode && matchQuery
        }
        EducationListUiState(
            query = query,
            selectedCode = selected,
            allItems = items,
            filteredItems = filtered,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EducationListUiState())

    init {
        viewModelScope.launch { homeRepository.seedEducationIfEmpty() }
    }

    fun onEvent(event: EducationEvent) {
        when (event) {
            is EducationEvent.QueryChanged -> queryFlow.value = event.query.take(60)
            is EducationEvent.FilterSelected -> filterFlow.value = event.code
        }
    }

    fun observeDetail(diseaseCode: String): StateFlow<EducationItem?> =
        homeRepository.observeEducationByCode(diseaseCode)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
