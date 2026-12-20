package com.example.healio.ui.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.data.repository.EducationItem
import com.example.healio.data.repository.LastSessionSummary
import com.example.healio.ui.history.formatIso
import com.example.healio.ui.history.triageChipColors
import com.example.healio.ui.result.Chip
import com.example.healio.ui.theme.DangerBg
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.HealioTealLight
import com.example.healio.ui.theme.WarnBg
import com.example.healio.ui.theme.WarnText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: HomeViewModel,
    onNavigateToConsent: () -> Unit,
    onNavigateToResumeDraft: (String) -> Unit,
    onNavigateToSessionDetail: (Long) -> Unit,
    onNavigateToEducationDetail: (String) -> Unit,
    onNavigateToNotifications: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                HomeEffect.NavigateToConsent -> onNavigateToConsent()
                is HomeEffect.NavigateToResumeDraft -> onNavigateToResumeDraft(effect.draftId)
                is HomeEffect.NavigateToSessionDetail -> onNavigateToSessionDetail(effect.sessionId)
                is HomeEffect.NavigateToEducationDetail -> onNavigateToEducationDetail(effect.diseaseCode)
                HomeEffect.NavigateToNotifications -> onNavigateToNotifications()
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { vm.onEvent(HomeEvent.Refresh) },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header") {
                HomeHeader(
                    firstName = state.firstName,
                    unreadCount = state.snapshot.unreadNotifCount,
                    onClickNotifications = { vm.onEvent(HomeEvent.OpenNotifications) },
                )
            }

            if (state.syncError != null) {
                item(key = "offline_banner") {
                    OfflineErrorBanner(
                        message = state.syncError!!,
                        onRetry = { vm.onEvent(HomeEvent.RetrySync) },
                    )
                }
            }

            if (state.snapshot.pendingSyncCount > 0) {
                item(key = "pending_sync") {
                    PendingSyncBanner(
                        count = state.snapshot.pendingSyncCount,
                        onSyncNow = { vm.onEvent(HomeEvent.RetrySync) },
                    )
                }
            }

            item(key = "primary_actions") {
                PrimaryActionSection(
                    hasDraft = state.snapshot.activeDraft != null,
                    onStartScreening = { vm.onEvent(HomeEvent.StartScreeningClick) },
                    onEmergency = { vm.onEvent(HomeEvent.OpenEmergencySheet) },
                )
            }

            item(key = "last_session_title") {
                Text(
                    "Skrining terakhir",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
            }

            item(key = "last_session_body") {
                when {
                    state.showSkeleton -> SkeletonCard()
                    state.snapshot.lastSession != null -> LastSessionCard(
                        session = state.snapshot.lastSession!!,
                        onClick = { vm.onEvent(HomeEvent.OpenLastSession) },
                    )
                    else -> EmptyHistoryCard(
                        onStartFirst = { vm.onEvent(HomeEvent.StartScreeningClick) },
                    )
                }
            }

            item(key = "education_header") {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Edukasi pencernaan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        "Siap offline",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            item(key = "education_carousel") {
                if (state.showSkeleton && state.snapshot.educationItems.isEmpty()) {
                    SkeletonCard()
                } else {
                    EducationCarousel(
                        items = state.snapshot.educationItems,
                        onOpen = { vm.onEvent(HomeEvent.OpenEducation(it)) },
                    )
                }
            }

            item(key = "disclaimer") {
                Surface(color = WarnBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Penting: Screna adalah alat bantu skrining awal dan edukasi, bukan pengganti pemeriksaan tenaga medis. Hasil skrining bukan diagnosis. Keadaan darurat: hubungi 119.",
                        color = WarnText,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }

    if (state.showDraftDialog) {
        AlertDialog(
            onDismissRequest = { vm.onEvent(HomeEvent.DismissDraftDialog) },
            title = { Text("Lanjutkan skrining sebelumnya?") },
            text = {
                Text("Ada draf skrining yang belum selesai tersimpan di perangkat ini. Anda dapat melanjutkannya atau memulai skrining baru.")
            },
            confirmButton = {
                Button(onClick = { vm.onEvent(HomeEvent.ResumeDraft) }) {
                    Text("Lanjutkan draf")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.onEvent(HomeEvent.StartNewDiscardDraft) }) {
                    Text("Mulai baru")
                }
            },
        )
    }

    if (state.showEmergencySheet) {
        EmergencyBottomSheet(
            context = context,
            onDismiss = { vm.onEvent(HomeEvent.DismissEmergencySheet) },
        )
    }
}

@Composable
private fun HomeHeader(
    firstName: String,
    unreadCount: Int,
    onClickNotifications: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "Halo, $firstName",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "Kenali tanda bahaya lebih awal, ketahui langkah yang tepat.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onClickNotifications) {
            BadgedBox(
                badge = {
                    if (unreadCount > 0) {
                        Badge { Text(if (unreadCount > 99) "99+" else unreadCount.toString()) }
                    }
                },
            ) {
                Icon(
                    Icons.Filled.Notifications,
                    contentDescription = if (unreadCount > 0) "Notifikasi ($unreadCount belum dibaca)" else "Notifikasi",
                )
            }
        }
    }
}

@Composable
private fun OfflineErrorBanner(message: String, onRetry: () -> Unit) {
    Surface(
        color = WarnBg,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = WarnText)
            Text(
                message,
                color = WarnText,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) { Text("Coba lagi") }
        }
    }
}

@Composable
private fun PendingSyncBanner(count: Int, onSyncNow: () -> Unit) {
    Surface(color = HealioTealLight, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.Sync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                "$count sesi skrining menunggu sinkronisasi ke server.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onSyncNow) { Text("Sinkron") }
        }
    }
}

@Composable
private fun PrimaryActionSection(
    hasDraft: Boolean,
    onStartScreening: () -> Unit,
    onEmergency: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = HealioTealLight),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.MedicalServices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "Skrining awal gangguan pencernaan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    if (hasDraft) "Ada draf yang belum selesai. Lanjutkan atau mulai pemeriksaan baru (±4 menit, berjalan offline)."
                    else "Jawab pertanyaan singkat (±4 menit). Berjalan tanpa internet dan memeriksa tanda bahaya lebih dulu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onStartScreening,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text(if (hasDraft) "Lanjutkan / Mulai Skrining" else "Mulai Skrining")
                }
            }
        }

        Button(
            onClick = onEmergency,
            colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Icon(Icons.Filled.Emergency, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Darurat 119 / Cari IGD Terdekat", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LastSessionCard(session: LastSessionSummary, onClick: () -> Unit) {
    val (bg, fg) = triageChipColors(session.triageCode)
    val clickable = session.serverId != null && session.serverId > 0
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().then(if (clickable) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Chip("${session.triageCode} · ${session.triageName}", container = bg, color = fg)
                Text(
                    formatIso(session.createdAtIso),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                session.primarySuspectedName ?: session.complaintCategory,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    when {
                        session.isPendingSync -> "Tersimpan lokal · menunggu sinkronisasi"
                        session.isRedFlag -> "Tanda bahaya terdeteksi · bukan diagnosis"
                        else -> "Keluhan: ${session.complaintCategory} · bukan diagnosis"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (clickable) {
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = "Lihat detail skrining terakhir",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard(onStartFirst: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Belum ada riwayat skrining", fontWeight = FontWeight.Bold)
            }
            Text(
                "Lakukan skrining pertama Anda untuk mengetahui tingkat urgensi keluhan pencernaan dan panduan perawatan mandiri.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onStartFirst) { Text("Mulai skrining pertama") }
        }
    }
}

@Composable
private fun EducationCarousel(items: List<EducationItem>, onOpen: (String) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items, key = { it.diseaseCode }) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.width(250.dp).clickable { onOpen(item.diseaseCode) },
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            item.triageRange.ifBlank { item.diseaseCode },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        item.shortDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "Baca panduan →",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SkeletonCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().height(116.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.fillMaxWidth(0.4f).height(16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            )
            Box(
                Modifier.fillMaxWidth(0.85f).height(18.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            )
            Box(
                Modifier.fillMaxWidth(0.6f).height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            )
        }
    }
}

/**
 * Bottom Sheet Darurat 100% lokal (tidak memerlukan internet):
 * - Panggil 119 (ACTION_DIAL, tanpa izin CALL_PHONE).
 * - Cari IGD Terdekat (meminta izin ACCESS_COARSE_LOCATION; tetap membuka Maps bila izin ditolak).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmergencyBottomSheet(
    context: Context,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Baik izin diberikan maupun ditolak, tetap buka pencarian IGD terdekat di Maps (PRD F-5).
        openNearestErMaps(context)
        onDismiss()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = DangerRed)
                Text(
                    "Bantuan Darurat (100% Lokal)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = DangerRed,
                )
            }
            Surface(color = DangerBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Bila mengalami muntah darah, BAB hitam, nyeri perut hebat, nyeri dada menjalar, atau sangat lemas, segera hubungi layanan darurat atau menuju IGD terdekat.",
                    color = DangerRed,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
            Button(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:119")))
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Icon(Icons.Filled.Call, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Panggil 119", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Icon(Icons.Filled.LocalHospital, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Cari IGD Terdekat")
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Tutup")
            }
        }
    }
}

private fun openNearestErMaps(context: Context) {
    val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=IGD+terdekat")).apply {
        setPackage("com.google.android.apps.maps")
    }
    val opened = runCatching { context.startActivity(geoIntent) }.isSuccess
    if (!opened) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=IGD+terdekat")))
        }
    }
}
