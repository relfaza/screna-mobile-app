package com.example.screna.ui.education

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.LocalDining
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.screna.R
import com.example.screna.domain.education.EducationCategory
import com.example.screna.domain.education.MythFact
import com.example.screna.domain.education.RichEducationArticle
import com.example.screna.ui.components.Body3DViewMode
import com.example.screna.ui.components.InteractiveBody3DView
import com.example.screna.ui.components.LocalBottomDockClearance
import com.example.screna.ui.components.resolveAnatomySummary
import com.example.screna.ui.components.ScrenaBadgeTone
import com.example.screna.ui.components.ScrenaBanner
import com.example.screna.ui.components.ScrenaBannerTone
import com.example.screna.ui.components.ScrenaCard
import com.example.screna.ui.components.ScrenaEmptyState
import com.example.screna.ui.components.ScrenaFilterChip
import com.example.screna.ui.components.ScrenaLiquidGlassPage
import com.example.screna.ui.components.ScrenaPillBadge
import com.example.screna.ui.components.ScrenaPrimaryButton
import com.example.screna.ui.components.ScrenaSearchBar
import com.example.screna.ui.components.ScrenaSkyBackdrop
import com.example.screna.ui.components.ScrenaStatTile
import com.example.screna.ui.components.ScrenaStatTileRow
import com.example.screna.ui.components.ScrenaTopBar
import com.example.screna.ui.components.triageRangeBadgeTone
import com.example.screna.ui.components.triageRangeLabel
import com.example.screna.ui.result.ScrenaSegmentedTabs
import com.example.screna.ui.theme.ScrenaTheme

@Composable
fun EducationListScreen(
    vm: EducationViewModel,
    onOpenDetail: (String) -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dockClearance = LocalBottomDockClearance.current

    Box(modifier = Modifier.fillMaxSize()) {
        ScrenaSkyBackdrop(height = 240.dp)
        val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        LazyColumn(
            contentPadding = PaddingValues(
                start = ScrenaTheme.spacing.screenHorizontal,
                end = ScrenaTheme.spacing.screenHorizontal,
                top = topInset + 22.dp,
                bottom = ScrenaTheme.spacing.lg + dockClearance + bottomInset,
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
                        text = stringResource(R.string.edu_subtitle_rich, state.allArticles.size),
                        style = ScrenaTheme.textScale.footnote,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "stats") {
                ScrenaStatTileRow(
                    items = listOf(
                        ScrenaStatTile(
                            icon = Icons.Outlined.MedicalServices,
                            value = stringResource(R.string.edu_stat_diseases_val),
                            label = stringResource(R.string.edu_stat_diseases_lbl),
                        ),
                        ScrenaStatTile(
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            value = stringResource(R.string.edu_stat_guides_val),
                            label = stringResource(R.string.edu_stat_guides_lbl),
                        ),
                        ScrenaStatTile(
                            icon = Icons.Outlined.OfflinePin,
                            value = stringResource(R.string.edu_stat_offline_val),
                            label = stringResource(R.string.edu_stat_offline_lbl),
                        ),
                    ),
                )
            }

        item(key = "search") {
            ScrenaSearchBar(
                query = state.query,
                onQueryChange = { vm.onEvent(EducationEvent.QueryChanged(it)) },
                placeholder = stringResource(R.string.edu_search_placeholder_rich),
            )
        }

        item(key = "chips") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
                item(key = "all") {
                    ScrenaFilterChip(
                        label = stringResource(R.string.edu_filter_all),
                        selected = state.selectedCategory == null,
                        onClick = { vm.onEvent(EducationEvent.CategorySelected(null)) },
                    )
                }
                items(EducationCategory.entries, key = { it.name }) { cat ->
                    ScrenaFilterChip(
                        label = cat.label,
                        selected = state.selectedCategory == cat,
                        onClick = {
                            val next = if (state.selectedCategory == cat) null else cat
                            vm.onEvent(EducationEvent.CategorySelected(next))
                        },
                    )
                }
            }
        }

        if (state.filteredArticles.isEmpty()) {
            item(key = "empty") {
                ScrenaEmptyState(
                    title = stringResource(R.string.edu_empty_title),
                    description = stringResource(R.string.edu_empty_desc),
                    icon = Icons.Outlined.SearchOff,
                )
            }
        } else {
            items(state.filteredArticles, key = { it.code }) { article ->
                EducationArticleListCard(
                    article = article,
                    onClick = { onOpenDetail(article.code) },
                )
            }
        }
        }
    }
}

@Composable
private fun EducationArticleListCard(
    article: RichEducationArticle,
    onClick: () -> Unit,
) {
    val badgeText = if (article.isDiseaseProfile) {
        triageRangeLabel(article.badgeLabel, fallback = article.code)
    } else {
        article.badgeLabel
    }
    val badgeTone = when {
        article.isDiseaseProfile -> triageRangeBadgeTone(article.badgeLabel)
        article.isDangerBadge -> ScrenaBadgeTone.DANGER
        else -> ScrenaBadgeTone.CYAN
    }

    val customOrganRes: Int? = when {
        article.code.equals("P01", ignoreCase = true) || article.code.equals("P02", ignoreCase = true) -> R.drawable.ic_organ_esophagus_stomach
        article.code.equals("P03", ignoreCase = true) -> R.drawable.ic_organ_intestine_diarrhea
        article.code.equals("P04", ignoreCase = true) -> R.drawable.ic_organ_colon_constipation
        article.code.equals("P05", ignoreCase = true) -> R.drawable.ic_organ_appendix
        article.category == EducationCategory.NUTRITION -> R.drawable.ic_med_hydration
        else -> null
    }
    val thumbIcon = when {
        article.isDangerBadge -> Icons.Outlined.Emergency
        article.isDiseaseProfile -> Icons.Outlined.MedicalServices
        article.category == EducationCategory.NUTRITION -> Icons.Outlined.LocalDining
        article.category == EducationCategory.SAFETY -> Icons.Outlined.HealthAndSafety
        else -> Icons.AutoMirrored.Outlined.MenuBook
    }
    val thumbBg = if (badgeTone == ScrenaBadgeTone.DANGER) ScrenaTheme.colors.dangerBg else ScrenaTheme.colors.skyTint
    val thumbFg = if (badgeTone == ScrenaBadgeTone.DANGER) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.primary

    ScrenaCard(
        onClick = onClick,
        radius = 22.dp,
        contentPadding = ScrenaTheme.spacing.md,
        shadowElevation = 0.dp,
        modifier = Modifier.defaultMinSize(minHeight = 112.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(ScrenaTheme.radius.sm))
                    .background(thumbBg),
                contentAlignment = Alignment.Center,
            ) {
                if (customOrganRes != null) {
                    Icon(
                        painter = painterResource(customOrganRes),
                        contentDescription = null,
                        tint = thumbFg,
                        modifier = Modifier.size(25.dp),
                    )
                } else {
                    Icon(
                        imageVector = thumbIcon,
                        contentDescription = null,
                        tint = thumbFg,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ScrenaPillBadge(text = badgeText, tone = badgeTone)
                    Text(
                        text = stringResource(R.string.edu_read_minutes, article.readMinutes),
                        style = ScrenaTheme.textScale.caption2,
                        color = ScrenaTheme.colors.textTertiary,
                    )
                }
                Text(
                    text = article.title,
                    style = ScrenaTheme.textScale.headline.copy(lineHeight = 20.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = article.shortDescription,
                    style = ScrenaTheme.textScale.footnote.copy(lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = ScrenaTheme.colors.textTertiary,
                modifier = Modifier.size(18.dp),
            )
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
    val articleFlow = remember(diseaseCode) { vm.observeArticle(diseaseCode) }
    val article by articleFlow.collectAsStateWithLifecycle()

    if (article == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }
    val data = article!!

    val scroll = rememberScrollState()
    ScrenaLiquidGlassPage(
        title = data.title,
        onBack = onBack,
        isScrolled = scroll.value > 2,
    ) { topClearance ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .navigationBarsPadding()
                .padding(
                    start = ScrenaTheme.spacing.screenHorizontal,
                    end = ScrenaTheme.spacing.screenHorizontal,
                    top = topClearance + 14.dp,
                    bottom = 44.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
        ) {
            val badgeText = if (data.isDiseaseProfile) {
                stringResource(
                    R.string.edu_detail_meta,
                    triageRangeLabel(data.badgeLabel, fallback = "-"),
                )
            } else {
                stringResource(R.string.edu_guide_meta, data.badgeLabel, data.readMinutes)
            }
            val badgeTone = when {
                data.isDiseaseProfile -> triageRangeBadgeTone(data.badgeLabel)
                data.isDangerBadge -> ScrenaBadgeTone.DANGER
                else -> ScrenaBadgeTone.CYAN
            }

            ScrenaPillBadge(text = badgeText, tone = badgeTone)

            // Gambaran umum / mekanisme awam
            ScrenaCard {
                Text(
                    text = stringResource(R.string.edu_sec_overview),
                    style = ScrenaTheme.textScale.headline,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = data.overview,
                    style = ScrenaTheme.textScale.callout,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (data.isDiseaseProfile) {
                val eduAnatomy = remember(data.code) {
                    resolveAnatomySummary(diseaseCode = data.code)
                }
                if (eduAnatomy != null) {
                    InteractiveBody3DView(
                        mode = Body3DViewMode.READONLY_SUMMARY,
                        selectedCategories = eduAnatomy.categories,
                        selectedPainLocation = eduAnatomy.painLocation,
                        summaryTitle = stringResource(R.string.anatomy_summary_edu_title),
                        summaryBadge = eduAnatomy.focusBadge,
                        summarySubtitle = eduAnatomy.description,
                    )
                }
                DiseaseDetailContent(data)
            } else {
                GuideDetailContent(data)
            }

            // Mitos vs Fakta Klinis
            if (data.mythsVsFacts.isNotEmpty()) {
                MythsVsFactsCard(data.mythsVsFacts)
            }

            // Referensi Pedoman Klinis
            if (data.references.isNotEmpty()) {
                ScrenaCard {
                    Text(
                        text = stringResource(R.string.edu_sec_references),
                        style = ScrenaTheme.textScale.headline,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    data.references.forEachIndexed { idx, ref ->
                        Text(
                            text = "${idx + 1}. $ref",
                            style = ScrenaTheme.textScale.caption1,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun DiseaseDetailContent(data: RichEducationArticle) {
    var selectedTab by rememberSaveable(data.code) { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.result_edu_tab_do),
        stringResource(R.string.result_edu_tab_avoid),
        stringResource(R.string.edu_detail_tab_doctor_er),
    )

    if (data.typicalSymptoms.isNotEmpty()) {
        BulletSectionCard(
            title = stringResource(R.string.edu_sec_typical_symptoms),
            points = data.typicalSymptoms,
        )
    }

    if (data.causesAndTriggers.isNotEmpty()) {
        BulletSectionCard(
            title = stringResource(R.string.edu_sec_causes),
            points = data.causesAndTriggers,
        )
    }

    // Tab praktis Lakukan / Hindari / Ke Dokter & IGD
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
        if (selectedTab == 2 && data.emergencySigns.isNotEmpty()) {
            ScrenaBanner(
                title = stringResource(R.string.edu_sec_emergency_t1),
                message = data.emergencySigns.joinToString("\n") { "•  $it" },
                tone = ScrenaBannerTone.DANGER,
            )
        }
        if (bullets.isEmpty()) {
            Text(
                text = stringResource(R.string.edu_detail_no_selfcare),
                style = ScrenaTheme.textScale.callout,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            if (selectedTab == 2) {
                Text(
                    text = stringResource(R.string.edu_sec_doctor_t2),
                    style = ScrenaTheme.textScale.subheadline.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            bullets.forEach { point ->
                Text(
                    text = "•  $point",
                    style = ScrenaTheme.textScale.callout,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun GuideDetailContent(data: RichEducationArticle) {
    data.sections.forEach { section ->
        ScrenaCard {
            Text(
                text = section.heading,
                style = ScrenaTheme.textScale.headline,
                color = MaterialTheme.colorScheme.onSurface,
            )
            section.summary?.takeIf { it.isNotBlank() }?.let { summary ->
                Text(
                    text = summary,
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            section.points.forEach { point ->
                Text(
                    text = "•  $point",
                    style = ScrenaTheme.textScale.callout,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun BulletSectionCard(title: String, points: List<String>) {
    ScrenaCard {
        Text(
            text = title,
            style = ScrenaTheme.textScale.headline,
            color = MaterialTheme.colorScheme.onSurface,
        )
        points.forEach { point ->
            Text(
                text = "•  $point",
                style = ScrenaTheme.textScale.callout,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun MythsVsFactsCard(items: List<MythFact>) {
    ScrenaCard {
        Text(
            text = stringResource(R.string.edu_sec_myths_facts),
            style = ScrenaTheme.textScale.headline,
            color = MaterialTheme.colorScheme.onSurface,
        )
        items.forEach { pair ->
            Surface(
                color = ScrenaTheme.colors.surfaceSubtle,
                shape = RoundedCornerShape(ScrenaTheme.radius.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(ScrenaTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs),
                ) {
                    Text(
                        text = stringResource(R.string.edu_myth_prefix, pair.myth),
                        style = ScrenaTheme.textScale.subheadline.copy(fontWeight = FontWeight.SemiBold),
                        color = ScrenaTheme.colors.dangerFg,
                    )
                    Text(
                        text = stringResource(R.string.edu_fact_prefix, pair.fact),
                        style = ScrenaTheme.textScale.callout,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
