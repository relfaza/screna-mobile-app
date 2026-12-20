package com.example.healio.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.data.repository.HistorySessionItem
import com.example.healio.ui.result.Chip
import com.example.healio.ui.result.ResultContent
import com.example.healio.ui.result.ScreeningPdfExporter
import com.example.healio.ui.theme.DangerBg
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.HealioTealLight
import com.example.healio.ui.theme.WarnBg
import com.example.healio.ui.theme.WarnText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH.mm", Locale.forLanguageTag("id-ID"))

fun formatTime(ms: Long): String = dateFormat.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))

fun parseIso(iso: String?): Instant? = iso?.let { runCatching { Instant.parse(it) }.getOrNull() }

fun formatIso(iso: String?): String = parseIso(iso)?.let { formatTime(it.toEpochMilli()) } ?: "-"

fun triageChipColors(code: String): Pair<Color, Color> = when (code) {
    "T1" -> Color(0xFFFDECEA) to Color(0xFFC62828)
    "T2" -> Color(0xFFFFF4E0) to Color(0xFFB26A00)
    else -> Color(0xFFE8F5E9) to Color(0xFF2E7D32)
}

/**
 * S7 — Linimasa Riwayat Skrining (offline-first dari Room + sync GET /api/screenings):
 * Filter triase (T1/T2/T3), filter periode (7/30 hari), pagination, pull-to-refresh, & empty state CTA.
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

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { vm.onEvent(HistoryListEvent.Refresh) },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header") {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Riwayat skrining",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Button(onClick = onNewScreening) { Text("+ Skrining") }
                }
            }

            if (state.syncBanner != null) {
                item(key = "sync_banner") {
                    Surface(color = WarnBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = WarnText)
                            Text(state.syncBanner!!, color = WarnText, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = { vm.onEvent(HistoryListEvent.Refresh) }) { Text("Coba lagi") }
                        }
                    }
                }
            }

            // Filter Triase (T1 / T2 / T3)
            item(key = "triage_filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TriageFilter.entries, key = { it.name }) { filter ->
                        FilterChip(
                            selected = state.triageFilter == filter,
                            onClick = { vm.onEvent(HistoryListEvent.SelectTriage(filter)) },
                            label = { Text(filter.label) },
                        )
                    }
                }
            }

            // Filter Periode (7 hari / 30 hari)
            item(key = "period_filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PeriodFilter.entries, key = { it.name }) { filter ->
                        FilterChip(
                            selected = state.periodFilter == filter,
                            onClick = { vm.onEvent(HistoryListEvent.SelectPeriod(filter)) },
                            label = { Text(filter.label) },
                        )
                    }
                }
            }

            when {
                state.isInitialLoading -> item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                state.totalCachedCount == 0 -> item(key = "empty_all") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Belum ada riwayat skrining", fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "Hasil skrining yang Anda lakukan akan tersimpan otomatis di perangkat dan akun Anda untuk pemantauan maupun berbagi ke dokter.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = onNewScreening, modifier = Modifier.fillMaxWidth()) {
                                Text("Mulai Skrining Pertama")
                            }
                        }
                    }
                }

                state.items.isEmpty() -> item(key = "empty_filtered") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Tidak ada riwayat yang cocok dengan filter yang dipilih.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(onClick = {
                            vm.onEvent(HistoryListEvent.SelectTriage(TriageFilter.ALL))
                            vm.onEvent(HistoryListEvent.SelectPeriod(PeriodFilter.ALL))
                        }) { Text("Reset filter") }
                    }
                }

                else -> {
                    val dueItems = state.items.filter {
                        it.triageCode != "T1" && parseIso(it.nextCheckAtIso)?.isBefore(now) == true
                    }.take(2)
                    dueItems.forEach { due ->
                        item(key = "due-${due.localId}") {
                            Card(colors = CardDefaults.cardColors(containerColor = WarnBg), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "Waktunya cek ulang keluhan ${due.complaintCategory} (${formatIso(due.createdAtIso)}). Apakah membaik?",
                                        color = WarnText,
                                    )
                                    TextButton(onClick = onNewScreening) { Text("Skrining ulang") }
                                }
                            }
                        }
                    }

                    items(state.items, key = { it.localId }) { item ->
                        HistoryItemCard(item = item, onOpen = onOpen, onOpenLocal = onOpenLocal)
                    }

                    if (state.hasMore) {
                        item(key = "load_more") {
                            OutlinedButton(
                                onClick = { vm.onEvent(HistoryListEvent.LoadMore) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Muat lebih banyak (${state.items.size}/${state.totalMatchedCount})")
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
    Card(
        onClick = {
            if (serverId != null && serverId > 0) onOpen(serverId)
            else onOpenLocal(item.localId)
        },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(item.complaintCategory, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Chip(item.triageCode, container = bg, color = fg)
            }
            Text(item.triageName, style = MaterialTheme.typography.labelLarge, color = fg)
            Text(
                formatIso(item.createdAtIso) + " · " +
                    if (item.isRedFlag) "Tanda bahaya" else (item.primarySuspectedName ?: "Tidak teridentifikasi spesifik"),
                style = MaterialTheme.typography.bodySmall,
                color = if (item.isRedFlag) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (item.isPendingSync) {
                Text(
                    "Menunggu sinkronisasi server · ketuk untuk lihat salinan lokal atau tarik untuk sinkronkan",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarnText,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            item.nextCheckAtIso?.let {
                Text("Cek ulang: ${formatIso(it)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (item.activeShares > 0) {
                Text(
                    "Dibagikan ke dokter (${item.activeShares} akses aktif)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/**
 * S7 — Detail Sesi Riwayat:
 * Jawaban, Skor/Dugaan, Jejak Aturan, Catatan Dokter, Status Berbagi + Cabut Akses seketika,
 * Unduh PDF lokal (offline), Bagikan ke Dokter (masuk S8 Wizard), dan Hapus Sesi.
 */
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

    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                HistoryDetailEffect.Deleted -> onDeleted()
            }
        }
    }

    when {
        state.isLoading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return
        }
        state.error != null && state.detail == null -> {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Text("Detail Riwayat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                if (state.isForbidden) {
                    Surface(color = DangerBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = DangerRed)
                            Text(state.error!!, color = DangerRed)
                        }
                    }
                } else {
                    ErrorCard(state.error!!, onRetry = { vm.onEvent(HistoryDetailEvent.Reload) })
                }
            }
            return
        }
    }

    val detail = state.detail ?: return
    val answers = remember(detail) { detail.answers.associate { it.code to it.answer } }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(
                detail.summary.keluhanUtama,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        }

        Text(
            "${formatIso(detail.summary.createdAt)} · selesai dalam ${detail.durationSeconds} detik · basis pengetahuan v${detail.summary.kbVersion}" +
                (detail.summary.nextCheckAt?.let { " · cek ulang ${formatIso(it)}" } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        state.offlineBanner?.let { banner ->
            Surface(color = WarnBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.CloudOff, contentDescription = null, tint = WarnText)
                    Text(banner, color = WarnText, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    if (!state.isLocalPending) {
                        TextButton(onClick = { vm.onEvent(HistoryDetailEvent.Reload) }) { Text("Coba lagi") }
                    }
                }
            }
        }

        // Aksi Cepat Detail Sesi (S7 -> S8 Bagikan ke Dokter / Unduh PDF lokal)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                enabled = !state.isLocalPending,
                onClick = {
                    if (state.isOfflineCache) {
                        vm.onEvent(
                            HistoryDetailEvent.SetActionMessage(
                                "Berbagi ke dokter memerlukan koneksi internet. Anda tetap bisa mengunduh ringkasan PDF secara offline."
                            )
                        )
                    } else {
                        onOpenShareWizard()
                    }
                },
                modifier = Modifier.weight(1f).height(50.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Bagikan")
            }
            OutlinedButton(
                enabled = !exportingPdf,
                onClick = {
                    exportingPdf = true
                    scope.launch {
                        val ok = ScreeningPdfExporter.exportSessionDetail(context, detail, state.kb)
                        vm.onEvent(
                            HistoryDetailEvent.SetActionMessage(
                                if (ok) "Ringkasan PDF lokal berhasil dibuat." else "Gagal membuat file PDF."
                            )
                        )
                        exportingPdf = false
                    }
                },
                modifier = Modifier.weight(1f).height(50.dp),
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (exportingPdf) "Membuat…" else "Unduh PDF")
            }
        }

        state.actionMessage?.let { msg ->
            Surface(color = HealioTealLight, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                Text(msg, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }

        ResultContent(detail.result, state.kb, answers)

        // Bagian Manajemen Izin & Catatan Dokter (Swimlane 4)
        if (!state.isLocalPending) {
            SharesManagementSection(
                shares = detail.shares,
                isBusy = state.isBusyAction || state.isOfflineCache,
                onOpenShareWizard = onOpenShareWizard,
                onRequestRevoke = { shareId -> vm.onEvent(HistoryDetailEvent.RequestRevoke(shareId)) },
            )

            OutlinedButton(
                onClick = { vm.onEvent(HistoryDetailEvent.RequestDelete) },
                enabled = !state.isBusyAction && !state.isOfflineCache,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text(if (state.isBusyAction) "Memproses…" else "Hapus data skrining ini") }
        }
    }

    // Dialog Konfirmasi Cabut Akses Seketika
    if (state.pendingRevokeShareId != null) {
        val target = detail.shares.firstOrNull { it.id == state.pendingRevokeShareId }
        AlertDialog(
            onDismissRequest = { if (!state.isBusyAction) vm.onEvent(HistoryDetailEvent.DismissRevoke) },
            title = { Text("Cabut akses dokter?") },
            text = {
                Text(
                    "${target?.doctorName ?: "Dokter dengan kode akses ini"} tidak akan bisa membuka hasil skrining ini lagi (status dicabut seketika). " +
                        "Catatan yang sudah ditulis dokter tetap tersimpan."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isBusyAction,
                    onClick = { vm.onEvent(HistoryDetailEvent.ConfirmRevoke) },
                ) { Text(if (state.isBusyAction) "Mencabut…" else "Cabut akses", color = DangerRed) }
            },
            dismissButton = {
                TextButton(enabled = !state.isBusyAction, onClick = { vm.onEvent(HistoryDetailEvent.DismissRevoke) }) {
                    Text("Batal")
                }
            },
        )
    }

    // Dialog Konfirmasi Hapus Permanen
    if (state.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { vm.onEvent(HistoryDetailEvent.DismissDelete) },
            title = { Text("Hapus data skrining?") },
            text = {
                Text(
                    "Jawaban, hasil, jejak penalaran, pengingat, dan semua akses berbagi ke dokter untuk skrining ini " +
                        "akan dihapus permanen dari akun Anda dan perangkat. Tindakan ini tidak dapat dibatalkan."
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.onEvent(HistoryDetailEvent.ConfirmDelete) }) {
                    Text("Hapus permanen", color = DangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.onEvent(HistoryDetailEvent.DismissDelete) }) { Text("Batal") }
            },
        )
    }
}

@Composable
fun ErrorCard(message: String, onRetry: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(message, color = MaterialTheme.colorScheme.onSurface)
            Button(onClick = onRetry) { Text("Coba lagi") }
        }
    }
}
