package com.example.healio.ui.education

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healio.data.repository.HomeRepository
import com.example.healio.domain.education.DigestiveEducationCatalog
import com.example.healio.domain.education.EducationCategory
import com.example.healio.domain.education.RichEducationArticle
import com.example.healio.domain.model.KnowledgeBase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class EducationListUiState(
    val query: String = "",
    val selectedCategory: EducationCategory? = null,
    val allArticles: List<RichEducationArticle> = emptyList(),
    val filteredArticles: List<RichEducationArticle> = emptyList(),
)

sealed interface EducationEvent {
    data class QueryChanged(val query: String) : EducationEvent
    data class CategorySelected(val category: EducationCategory?) : EducationEvent
}

/**
 * ViewModel Tab Edukasi (F-9): memuat 5 profil gangguan pencernaan dari cache Room/KB
 * yang diperkaya + 8 panduan praktis pencernaan berbasis pedoman klinis (100% offline-ready & siap KB v2).
 */
class EducationViewModel(
    private val homeRepository: HomeRepository,
    private val loadKnowledgeBase: (suspend () -> KnowledgeBase)? = null,
    private val knowledgeBaseFlow: Flow<KnowledgeBase?>? = null,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val categoryFlow = MutableStateFlow<EducationCategory?>(null)
    private val kbFlow = MutableStateFlow<KnowledgeBase?>(null)

    private val allArticlesFlow: StateFlow<List<RichEducationArticle>> = combine(
        homeRepository.observeEducationList(),
        kbFlow,
    ) { items, kb ->
        val kbDiseaseByCode = kb?.diseases?.associateBy { it.code }.orEmpty()
        val diseases = items.map { item ->
            DigestiveEducationCatalog.enrichDisease(item, kbDiseaseByCode[item.diseaseCode])
        }
        val guides = DigestiveEducationCatalog.guidesFor(kb)
        diseases + guides
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DigestiveEducationCatalog.guidesFor(null),
        )

    val uiState: StateFlow<EducationListUiState> = combine(
        allArticlesFlow,
        queryFlow,
        categoryFlow,
    ) { articles, query, category ->
        val normalized = query.trim().lowercase()
        val filtered = articles.filter { article ->
            val matchCat = category == null || article.category == category
            val matchQuery = normalized.isEmpty() || matchesSearch(article, normalized)
            matchCat && matchQuery
        }
        EducationListUiState(
            query = query,
            selectedCategory = category,
            allArticles = articles,
            filteredArticles = filtered,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EducationListUiState())

    init {
        viewModelScope.launch {
            homeRepository.seedEducationIfEmpty()
            kbFlow.value = runCatching { loadKnowledgeBase?.invoke() }.getOrNull()
        }
        knowledgeBaseFlow?.let { stream ->
            viewModelScope.launch {
                stream.filterNotNull().collect { latest ->
                    kbFlow.value = latest
                }
            }
        }
    }

    fun onEvent(event: EducationEvent) {
        when (event) {
            is EducationEvent.QueryChanged -> queryFlow.value = event.query.take(60)
            is EducationEvent.CategorySelected -> categoryFlow.value = event.category
        }
    }

    /** Mengamati artikel detail baik untuk penyakit (P01–P05) maupun panduan praktis (GUIDE_*). */
    fun observeArticle(code: String): StateFlow<RichEducationArticle?> = combine(
        homeRepository.observeEducationByCode(code),
        kbFlow,
    ) { item, kb ->
        if (item != null) {
            val kbDisease = kb?.diseases?.firstOrNull { it.code == code }
            DigestiveEducationCatalog.enrichDisease(item, kbDisease)
        } else {
            DigestiveEducationCatalog.findGuide(code, kb)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DigestiveEducationCatalog.findGuide(code, kbFlow.value),
        )

    private fun matchesSearch(article: RichEducationArticle, q: String): Boolean {
        if (article.title.lowercase().contains(q)) return true
        if (article.shortDescription.lowercase().contains(q)) return true
        if (article.code.lowercase().contains(q)) return true
        if (article.searchKeywords.lowercase().contains(q)) return true
        if (article.overview.lowercase().contains(q)) return true
        if (article.typicalSymptoms.any { it.lowercase().contains(q) }) return true
        if (article.causesAndTriggers.any { it.lowercase().contains(q) }) return true
        if (article.doList.any { it.lowercase().contains(q) }) return true
        if (article.avoidList.any { it.lowercase().contains(q) }) return true
        if (article.seeDoctorList.any { it.lowercase().contains(q) }) return true
        if (article.emergencySigns.any { it.lowercase().contains(q) }) return true
        if (article.sections.any { s ->
                s.heading.lowercase().contains(q) ||
                    s.summary?.lowercase()?.contains(q) == true ||
                    s.points.any { it.lowercase().contains(q) }
            }
        ) return true
        if (article.mythsVsFacts.any { it.myth.lowercase().contains(q) || it.fact.lowercase().contains(q) }) return true
        return false
    }
}
