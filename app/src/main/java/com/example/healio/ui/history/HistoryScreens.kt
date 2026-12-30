package com.example.healio.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.R
import com.example.healio.data.repository.HistorySessionItem
import com.example.healio.ui.components.Body3DViewMode
import com.example.healio.ui.components.InteractiveBody3DView
import com.example.healio.ui.components.LocalBottomDockClearance
import com.example.healio.ui.components.resolveAnatomySummary
import com.example.healio.ui.components.ScrenaBadgeTone
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaDestructiveButton
import com.example.healio.ui.components.ScrenaDialog
import com.example.healio.ui.components.ScrenaEmptyState
import com.example.healio.ui.components.ScrenaErrorState
import com.example.healio.ui.components.ScrenaFilterChip
import com.example.healio.ui.components.ScrenaIosSegmentedControl
import com.example.healio.ui.components.ScrenaObsidianButton
import com.example.healio.ui.components.ScrenaPillBadge
import com.example.healio.ui.components.ScrenaPrimaryButton
import com.example.healio.ui.components.ScrenaSecondaryButton
import com.example.healio.ui.components.ScrenaSegmentOption
import com.example.healio.ui.components.ScrenaSkeletonCard
import com.example.healio.ui.components.ScrenaSkyBackdrop
import com.example.healio.ui.components.ScrenaTintedCard
import com.example.healio.ui.components.ScrenaTopBar
import com.example.healio.ui.components.triageLabel
import com.example.healio.ui.result.ResultContent
import com.example.healio.ui.result.ScreeningPdfExporter
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.triageSurfaceColors
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH.mm", Locale.forLanguageTag("id-ID"))

fun formatTime(ms: Long): String = dateFormat.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))

fun parseIso(iso: String?): Instant? = iso?.let { runCatching { Instant.parse(it) }.getOrNull() }

fun formatIso(iso: String?): String = parseIso(iso)?.let { formatTime(it.toEpochMilli()) } ?: "-"

@Composable
fun triageChipColors(code: String): Pair<Color, Color> = triageSurfaceColors(code)

/**
 * S7 — Linimasa Riwayat Skrining (offline-first dari Room + sync GET /api/screenings).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    vm: HistoryListViewModel,
    onOpen: (Long) -> Unit,
    onOpenLocal: (String) -> Unit = {},
    onNewScreening: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val now = remember { Instant.now() }

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dockClearance = LocalBottomDockClearance.current

    Box(modifier = Modifier.fillMaxSize()) {
        ScrenaSkyBackdrop(height = 220.dp)
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { vm.onEvent(HistoryListEvent.Refresh) },
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = ScrenaTheme.spacing.screenHorizontal,
                    end = ScrenaTheme.spacing.screenHorizontal,
                    top = ScrenaTheme.spacing.lg,
                    bottom = ScrenaTheme.spacing.lg + dockClearance + bottomInset,
                ),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.history_title),
                            style = ScrenaTheme.textScale.largeTitle,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        ScrenaObsidianButton(
                            text = stringResource(R.string.history_cta_new),
                            leadingIcon = Icons.Outlined.Add,
                            height = ScrenaTheme.spacing.compactButtonHeight,
                            pill = true,
                            fullWidth = false,
                            onClick = onNewScreening,
                        )
                    }
                }

            if (state.syncBanner != null) {
                item(key = "sync_banner") {
                    ScrenaBanner(
                        message = state.syncBanner!!,
                        tone = ScrenaBannerTone.WARNING,
                        icon = Icons.Outlined.CloudOff,
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = { vm.onEvent(HistoryListEvent.Refresh) },
                        compact = true,
                    )
                }
            }

            item(key = "triage_filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
                    items(TriageFilter.entries, key = { it.name }) { filter ->
                        ScrenaFilterChip(
                            label = filter.label,
                            selected = state.triageFilter == filter,
                            onClick = { vm.onEvent(HistoryListEvent.SelectTriage(filter)) },
                        )
                    }
                }
            }

            item(key = "period_filters") {
                val periods = PeriodFilter.entries
                val selectedIdx = periods.indexOf(state.periodFilter).coerceAtLeast(0)
                ScrenaIosSegmentedControl(
                    options = periods.map { filter ->
                        val shortLabel = when (filter) {
                            PeriodFilter.ALL -> "Semua"
                            PeriodFilter.DAYS_7 -> "7 Hari"
                            PeriodFilter.DAYS_30 -> "30 Hari"
                        }
                        ScrenaSegmentOption(label = shortLabel)
                    },
                    selectedIndex = selectedIdx,
                    onSelect = { idx -> vm.onEvent(HistoryListEvent.SelectPeriod(periods[idx])) },
                )
            }

            when {
                state.isInitialLoading -> items(3, key = { "skeleton_$it" }) {
                    ScrenaSkeletonCard()
                }

                state.totalCachedCount == 0 -> item(key = "empty_all") {
                    ScrenaEmptyState(
                        title = stringResource(R.string.history_empty_title),
                        description = stringResource(R.string.history_empty_desc),
                        icon = Icons.Outlined.HealthAndSafety,
                        actionLabel = stringResource(R.string.history_empty_cta),
                        onAction = onNewScreening,
                    )
                }

                state.items.isEmpty() -> item(key = "empty_filtered") {
                    ScrenaEmptyState(
                        title = stringResource(R.string.history_empty_filtered_title),
                        description = stringResource(R.string.history_empty_filtered_desc),
                        icon = Icons.Outlined.FilterListOff,
                        actionLabel = stringResource(R.string.history_reset_filter),
                        onAction = {
                            vm.onEvent(HistoryListEvent.SelectTriage(TriageFilter.ALL))
                            vm.onEvent(HistoryListEvent.SelectPeriod(PeriodFilter.ALL))
                        },
                    )
                }

                else -> {
                    val dueItems = state.items.filter {
                        it.triageCode != "T1" && parseIso(it.nextCheckAtIso)?.isBefore(now) == true
                    }.take(2)
                    dueItems.forEach { due ->
                        item(key = "due-${due.localId}") {
                            ScrenaBanner(
                                message = stringResource(
                                    R.string.history_due_reminder,
                                    due.complaintCategory,
                                    formatIso(due.createdAtIso),
                                ),
                                tone = ScrenaBannerTone.WARNING,
                                actionLabel = stringResource(R.string.history_rescreen_action),
                                onAction = onNewScreening,
                            )
                        }
                    }

                    items(state.items, key = { it.localId }) { item ->
                        HistoryItemCard(item = item, onOpen = onOpen, onOpenLocal = onOpenLocal)
                    }

                    if (state.hasMore) {
                        item(key = "load_more") {
                            ScrenaSecondaryButton(
                                text = stringResource(R.string.history_load_more, state.items.size, state.totalMatchedCount),
                                onClick = { vm.onEvent(HistoryListEvent.LoadMore) },
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun HistoryItemCard(
    item: HistorySessionItem,
    onOpen: (Long) -> Unit,
    onOpenLocal: (String) -> Unit,
) {
    val (bg, fg) = triageChipColors(item.triageCode)
    val serverId = item.serverId

    ScrenaCard(
        onClick = {
            if (serverId != null && serverId > 0) onOpen(serverId)
            else onOpenLocal(item.localId)
        },
        contentPadding = ScrenaTheme.spacing.md,
    ) {
        // Baris 1: Judul Keluhan & Badge Status Triase
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
        ) {
            Text(
                text = item.complaintCategory,
                style = ScrenaTheme.textScale.headline,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            ScrenaPillBadge(text = triageLabel(item.triageCode), containerColor = bg, contentColor = fg)
        }

        // Baris 2: Kategori Penanganan / Dugaan Utama
        val secondaryLine = when {
            item.isRedFlag -> stringResource(R.string.history_red_flag_label)
            !item.primarySuspectedName.isNullOrBlank() -> "${item.triageName} · ${item.primarySuspectedName}"
            else -> item.triageName
        }
        Text(
            text = secondaryLine,
            style = ScrenaTheme.textScale.footnote,
            color = if (item.isRedFlag) ScrenaTheme.colors.dangerFg else fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        // Baris 3: Tanggal & ikon status sinkronisasi kecil
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatIso(item.createdAtIso),
                style = ScrenaTheme.textScale.caption1,
                color = ScrenaTheme.colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (item.activeShares > 0) {
                    ScrenaPillBadge(
                        text = "${item.activeShares} berbagi",
                        tone = ScrenaBadgeTone.CYAN,
                    )
                }
                Icon(
                    imageVector = if (item.isPendingSync) Icons.Outlined.CloudUpload else Icons.Outlined.CloudDone,
                    contentDescription = stringResource(
                        if (item.isPendingSync) R.string.history_sync_pending_cd else R.string.history_sync_done_cd
                    ),
                    tint = if (item.isPendingSync) ScrenaTheme.colors.warnFg else ScrenaTheme.colors.textTertiary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * S7 — Detail Sesi Riwayat:
 * Jawaban, Skor/Dugaan, Jejak Aturan, Catatan Dokter, Status Berbagi + Cabut Akses seketika,
 * Unduh PDF lokal (offline), Bagikan ke Dokter (S8 Wizard), dan Hapus Sesi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDetailScreen(
    vm: HistoryDetailViewModel,
    onBack: () -> Unit,
    onOpenShareWizard: () -> Unit,
    onDeleted: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportingPdf by remember { mutableStateOf(false) }

    val shareOfflineMsg = stringResource(R.string.history_detail_share_offline_msg)
    val pdfOkMsg = stringResource(R.string.history_detail_pdf_ok)
    val pdfFailMsg = stringResource(R.string.history_detail_pdf_fail)

    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                HistoryDetailEffect.Deleted -> onDeleted()
            }
        }
    }

    when {
        state.isLoading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return
        }
        state.error != null && state.detail == null -> {
            Column(Modifier.fillMaxSize()) {
                ScrenaTopBar(title = stringResource(R.string.history_detail_title), onBack = onBack)
                Column(
                    modifier = Modifier.padding(
                        horizontal = ScrenaTheme.spacing.screenHorizontal,
                        vertical = ScrenaTheme.spacing.md,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
                ) {
                    if (state.isForbidden) {
                        ScrenaBanner(
                            message = state.error!!,
                            tone = ScrenaBannerTone.DANGER,
                            icon = Icons.Outlined.Lock,
                        )
                    } else {
                        ErrorCard(state.error!!, onRetry = { vm.onEvent(HistoryDetailEvent.Reload) })
                    }
                }
            }
            return
        }
    }

    val detail = state.detail ?: return
    val answers = remember(detail) { detail.answers.associate { it.code to it.answer } }
    val nextCheckSuffix = detail.summary.nextCheckAt?.let {
        stringResource(R.string.history_detail_meta_next, formatIso(it))
    }.orEmpty()

    Column(Modifier.fillMaxSize()) {
        ScrenaTopBar(title = detail.summary.keluhanUtama, onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = ScrenaTheme.spacing.screenHorizontal,
                    end = ScrenaTheme.spacing.screenHorizontal,
                    top = ScrenaTheme.spacing.sm,
                    bottom = 115.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
        ) {
            Text(
                text = stringResource(
                    R.string.history_detail_meta,
                    formatIso(detail.summary.createdAt),
                    detail.durationSeconds,
                    detail.summary.kbVersion,
                ) + nextCheckSuffix,
                style = ScrenaTheme.textScale.caption1,
                color = ScrenaTheme.colors.textTertiary,
            )

            state.offlineBanner?.let { banner ->
                ScrenaBanner(
                    message = banner,
                    tone = ScrenaBannerTone.WARNING,
                    icon = Icons.Outlined.CloudOff,
                    actionLabel = if (!state.isLocalPending) stringResource(R.string.action_retry) else null,
                    onAction = if (!state.isLocalPending) { { vm.onEvent(HistoryDetailEvent.Reload) } } else null,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ScrenaPrimaryButton(
                    text = stringResource(R.string.history_detail_share_btn),
                    leadingIcon = Icons.Outlined.Share,
                    enabled = !state.isLocalPending,
                    onClick = {
                        if (state.isOfflineCache) {
                            vm.onEvent(HistoryDetailEvent.SetActionMessage(shareOfflineMsg))
                        } else {
                            onOpenShareWizard()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                ScrenaSecondaryButton(
                    text = stringResource(if (exportingPdf) R.string.s6_pdf_making else R.string.action_download_pdf),
                    loading = exportingPdf,
                    leadingIcon = Icons.Outlined.PictureAsPdf,
                    onClick = {
                        exportingPdf = true
                        scope.launch {
                            val ok = ScreeningPdfExporter.exportSessionDetail(context, detail, state.kb)
                            vm.onEvent(HistoryDetailEvent.SetActionMessage(if (ok) pdfOkMsg else pdfFailMsg))
                            exportingPdf = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            state.actionMessage?.let { msg ->
                ScrenaBanner(message = msg, tone = ScrenaBannerTone.INFO)
            }

            val doctorNotes = remember(detail.shares) {
                detail.shares.filter { !it.doctorNote.isNullOrBlank() }
            }
            if (doctorNotes.isNotEmpty()) {
                ScrenaTintedCard(contentPadding = ScrenaTheme.spacing.md) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.history_detail_doctor_note_title),
                            style = ScrenaTheme.textScale.headline,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.semantics { heading() },
                        )
                        ScrenaPillBadge(
                            text = stringResource(R.string.history_detail_doctor_note_badge),
                            tone = ScrenaBadgeTone.CYAN,
                        )
                    }
                    doctorNotes.forEach { share ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val author = share.doctorName ?: stringResource(R.string.history_revoke_default_doctor)
                            val meta = if (!share.doctorNoteAt.isNullOrBlank()) {
                                "$author · ${formatIso(share.doctorNoteAt)}"
                            } else {
                                author
                            }
                            Text(
                                text = meta,
                                style = ScrenaTheme.textScale.caption1,
                                color = ScrenaTheme.colors.textTertiary,
                            )
                            Text(
                                text = share.doctorNote.orEmpty(),
                                style = ScrenaTheme.textScale.callout,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            val historyAnatomy = remember(detail, answers) {
                resolveAnatomySummary(
                    complaintLabel = detail.summary.keluhanUtama,
                    diseaseCode = detail.summary.dugaanUtama,
                    positiveAnswerCodes = answers.filterValues { it }.keys,
                )
            }
            if (historyAnatomy != null) {
                InteractiveBody3DView(
                    mode = Body3DViewMode.READONLY_SUMMARY,
                    selectedCategories = historyAnatomy.categories,
                    selectedPainLocation = historyAnatomy.painLocation,
                    summaryTitle = stringResource(R.string.anatomy_summary_history_title),
                    summaryBadge = historyAnatomy.focusBadge,
                    summarySubtitle = historyAnatomy.description,
                )
            }

            ResultContent(detail.result, state.kb, answers)

            if (!state.isLocalPending) {
                SharesManagementSection(
                    shares = detail.shares,
                    isBusy = state.isBusyAction || state.isOfflineCache,
                    onOpenShareWizard = onOpenShareWizard,
                    onRequestRevoke = { shareId -> vm.onEvent(HistoryDetailEvent.RequestRevoke(shareId)) },
                )

                ScrenaDestructiveButton(
                    text = stringResource(if (state.isBusyAction) R.string.history_detail_processing else R.string.history_detail_delete_btn),
                    solid = false,
                    leadingIcon = Icons.Outlined.DeleteOutline,
                    enabled = !state.isBusyAction && !state.isOfflineCache,
                    onClick = { vm.onEvent(HistoryDetailEvent.RequestDelete) },
                )
            }
        }
    }

    if (state.pendingRevokeShareId != null) {
        val target = detail.shares.firstOrNull { it.id == state.pendingRevokeShareId }
        val docName = target?.doctorName ?: stringResource(R.string.history_revoke_default_doctor)
        ScrenaDialog(
            onDismissRequest = { if (!state.isBusyAction) vm.onEvent(HistoryDetailEvent.DismissRevoke) },
            title = stringResource(R.string.history_revoke_title),
            message = stringResource(R.string.history_revoke_body, docName),
            confirmLabel = stringResource(if (state.isBusyAction) R.string.history_revoke_busy else R.string.history_revoke_confirm),
            onConfirm = { vm.onEvent(HistoryDetailEvent.ConfirmRevoke) },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { vm.onEvent(HistoryDetailEvent.DismissRevoke) },
            destructiveConfirm = true,
            confirmEnabled = !state.isBusyAction,
        )
    }

    if (state.showDeleteDialog) {
        ScrenaDialog(
            onDismissRequest = { vm.onEvent(HistoryDetailEvent.DismissDelete) },
            title = stringResource(R.string.history_delete_title),
            message = stringResource(R.string.history_delete_body),
            confirmLabel = stringResource(R.string.history_delete_confirm),
            onConfirm = { vm.onEvent(HistoryDetailEvent.ConfirmDelete) },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { vm.onEvent(HistoryDetailEvent.DismissDelete) },
            destructiveConfirm = true,
        )
    }
}

@Composable
fun ErrorCard(message: String, onRetry: () -> Unit) {
    ScrenaErrorState(
        title = stringResource(R.string.history_detail_error_title),
        message = message,
        onRetry = onRetry,
        retryLabel = stringResource(R.string.action_retry),
    )
}
