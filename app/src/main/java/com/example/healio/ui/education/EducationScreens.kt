package com.example.healio.ui.education

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.R
import com.example.healio.ui.components.ScrenaBadgeTone
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaEmptyState
import com.example.healio.ui.components.ScrenaFilterChip
import com.example.healio.ui.components.ScrenaPillBadge
import com.example.healio.ui.components.ScrenaPrimaryButton
import com.example.healio.ui.components.ScrenaSearchBar
import com.example.healio.ui.components.ScrenaTopBar
import com.example.healio.ui.result.ScrenaSegmentedTabs
import com.example.healio.ui.theme.ScrenaTheme

@Composable
fun EducationListScreen(
    vm: EducationViewModel,
    onOpenDetail: (String) -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = PaddingValues(
            horizontal = ScrenaTheme.spacing.screenHorizontal,
            vertical = ScrenaTheme.spacing.lg,
        ),
        verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
                Text(
                    text = stringResource(R.string.edu_title),
                    style = ScrenaTheme.textScale.largeTitle,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.edu_subtitle),
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "search") {
            ScrenaSearchBar(
                query = state.query,
                onQueryChange = { vm.onEvent(EducationEvent.QueryChanged(it)) },
                placeholder = stringResource(R.string.edu_search_placeholder),
            )
        }

        item(key = "chips") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
                item(key = "all") {
                    ScrenaFilterChip(
                        label = stringResource(R.string.edu_filter_all),
                        selected = state.selectedCode == null,
                        onClick = { vm.onEvent(EducationEvent.FilterSelected(null)) },
                    )
                }
                items(state.allItems, key = { it.diseaseCode }) { item ->
                    ScrenaFilterChip(
                        label = item.title.substringBefore(" ("),
                        selected = state.selectedCode == item.diseaseCode,
                        onClick = {
                            val next = if (state.selectedCode == item.diseaseCode) null else item.diseaseCode
                            vm.onEvent(EducationEvent.FilterSelected(next))
                        },
                    )
                }
            }
        }

        if (state.filteredItems.isEmpty()) {
            item(key = "empty") {
                ScrenaEmptyState(
                    title = stringResource(R.string.edu_empty_title),
                    description = stringResource(R.string.edu_empty_desc),
                    icon = Icons.Outlined.SearchOff,
                )
            }
        } else {
            items(state.filteredItems, key = { it.diseaseCode }) { item ->
                ScrenaCard(onClick = { onOpenDetail(item.diseaseCode) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.title,
                            style = ScrenaTheme.textScale.headline,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        ScrenaPillBadge(
                            text = item.triageRange.ifBlank { item.diseaseCode },
                            tone = ScrenaBadgeTone.CYAN,
                        )
                    }
                    Text(
                        text = item.shortDescription,
                        style = ScrenaTheme.textScale.footnote,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EducationDetailScreen(
    vm: EducationViewModel,
    diseaseCode: String,
    onBack: () -> Unit,
    onStartScreening: () -> Unit,
) {
    val detailFlow = remember(diseaseCode) { vm.observeDetail(diseaseCode) }
    val item by detailFlow.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable(diseaseCode) { mutableIntStateOf(0) }

    if (item == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }
    val data = item!!
    val tabs = listOf(
        stringResource(R.string.result_edu_tab_do),
        stringResource(R.string.result_edu_tab_avoid),
        stringResource(R.string.edu_detail_tab_doctor_er),
    )

    Column(Modifier.fillMaxSize()) {
        ScrenaTopBar(title = data.title, onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = ScrenaTheme.spacing.screenHorizontal,
                    vertical = ScrenaTheme.spacing.sm,
                ),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
        ) {
            ScrenaPillBadge(
                text = stringResource(R.string.edu_detail_meta, data.triageRange.ifBlank { "-" }, data.kbVersion),
                tone = ScrenaBadgeTone.CYAN,
            )
            Text(
                text = data.shortDescription,
                style = ScrenaTheme.textScale.body,
                color = MaterialTheme.colorScheme.onSurface,
            )

            ScrenaSegmentedTabs(
                tabs = tabs,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
            )

            val bullets = when (selectedTab) {
                0 -> data.doList
                1 -> data.avoidList
                else -> data.seeDoctorList
            }
            ScrenaCard {
                if (bullets.isEmpty()) {
                    Text(
                        text = stringResource(R.string.edu_detail_no_selfcare),
                        style = ScrenaTheme.textScale.callout,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    bullets.forEach { point ->
                        Text(
                            text = "•  $point",
                            style = ScrenaTheme.textScale.callout,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            ScrenaBanner(
                message = stringResource(R.string.edu_detail_disclaimer),
                tone = ScrenaBannerTone.WARNING,
            )

            ScrenaPrimaryButton(
                text = stringResource(R.string.edu_detail_cta),
                onClick = onStartScreening,
            )
        }
    }
}
