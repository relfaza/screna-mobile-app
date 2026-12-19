package com.example.healio.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.healio.AppContainer
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.SessionDetailDto
import com.example.healio.data.remote.SessionSummaryDto
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.ui.result.Chip
import com.example.healio.ui.result.ResultContent
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.WarnBg
import com.example.healio.ui.theme.WarnText
import kotlinx.coroutines.launch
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

/** Status pemuatan data dari server. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Failed(val message: String) : Load<Nothing>
    data class Ok<T>(val data: T) : Load<T>
}

@Composable
fun HistoryScreen(container: AppContainer, onOpen: (Long) -> Unit, onNewScreening: () -> Unit) {
    var state by remember { mutableStateOf<Load<List<SessionSummaryDto>>>(Load.Loading) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        state = Load.Loading
        state = try {
            Load.Ok(container.screenings.history())
        } catch (e: ApiException) {
            Load.Failed(e.message ?: "Riwayat tidak dapat dimuat.")
        }
    }
    val now = remember { Instant.now() }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Riwayat skrining", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Button(onClick = onNewScreening) { Text("+ Skrining") }
            }
        }
        when (val s = state) {
            Load.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            is Load.Failed -> item { ErrorCard(s.message, onRetry = { attempt++ }) }
            is Load.Ok -> {
                val list = s.data
                list.filter { it.triageCode != "T1" && parseIso(it.nextCheckAt)?.isBefore(now) == true }.take(3).forEach { due ->
                    item(key = "due-${due.id}") {
                        Card(colors = CardDefaults.cardColors(containerColor = WarnBg), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Waktunya cek ulang keluhan ${due.keluhanUtama} (${formatIso(due.createdAt)}). Apakah membaik?",
                                    color = WarnText,
                                )
                                TextButton(onClick = onNewScreening) { Text("Skrining ulang") }
                            }
                        }
                    }
                }
                if (list.isEmpty()) {
                    item {
                        Text(
                            "Belum ada hasil skrining di akun Anda. Hasil yang Anda simpan setelah skrining akan muncul di sini.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                }
                items(list, key = { it.id }) { item -> HistoryItem(item, onOpen) }
                item {
                    TextButton(onClick = { attempt++ }, modifier = Modifier.fillMaxWidth()) { Text("Muat ulang") }
                }
            }
        }
    }
}

@Composable
private fun HistoryItem(s: SessionSummaryDto, onOpen: (Long) -> Unit) {
    val (bg, fg) = triageChipColors(s.triageCode)
    Card(
        onClick = { onOpen(s.id) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(s.keluhanUtama, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Chip(s.triageCode, container = bg, color = fg)
            }
            Text(s.triageName, style = MaterialTheme.typography.labelLarge, color = fg)
            Text(
                formatIso(s.createdAt) + " · " +
                    if (s.isRedFlag) "Tanda bahaya" else (s.dugaanUtamaNama ?: "Tidak teridentifikasi spesifik"),
                style = MaterialTheme.typography.bodySmall,
                color = if (s.isRedFlag) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            s.nextCheckAt?.let {
                Text("Cek ulang: ${formatIso(it)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (s.activeShares > 0) {
                Text(
                    "Dibagikan ke dokter (${s.activeShares} akses aktif)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun HistoryDetailScreen(container: AppContainer, id: Long, onDeleted: () -> Unit) {
    var state by remember { mutableStateOf<Load<SessionDetailDto>>(Load.Loading) }
    var kb by remember { mutableStateOf<KnowledgeBase?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var confirmDelete by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }
    var sharing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(id, attempt) {
        kb = container.knowledgeBase.current()
        // Saat memuat ulang setelah berbagi/mencabut, tampilan lama dipertahankan agar tidak berkedip.
        if (state !is Load.Ok) state = Load.Loading
        state = try {
            Load.Ok(container.screenings.detail(id))
        } catch (e: ApiException) {
            Load.Failed(e.message ?: "Data skrining tidak dapat dimuat.")
        }
    }

    val detail = when (val s = state) {
        Load.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return
        }
        is Load.Failed -> {
            Column(Modifier.padding(16.dp)) { ErrorCard(s.message, onRetry = { attempt++ }) }
            return
        }
        is Load.Ok -> s.data
    }
    val answers = remember(detail) { detail.answers.associate { it.code to it.answer } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(detail.summary.keluhanUtama, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "${formatIso(detail.summary.createdAt)} · selesai dalam ${detail.durationSeconds} detik · basis pengetahuan v${detail.summary.kbVersion}" +
                (detail.summary.nextCheckAt?.let { " · cek ulang ${formatIso(it)}" } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ResultContent(detail.result, kb, answers)
        SharesSection(
            container = container,
            shares = detail.shares,
            onShare = { sharing = true },
            onChanged = { attempt++ },
        )
        deleteError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        OutlinedButton(
            onClick = { confirmDelete = true },
            enabled = !deleting,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (deleting) "Menghapus…" else "Hapus data skrining ini") }
    }

    if (sharing) {
        ShareDialog(
            container = container,
            sessionId = id,
            onDismiss = { sharing = false },
            onShared = { attempt++ },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus data skrining?") },
            text = {
                Text(
                    "Jawaban, hasil, jejak penalaran, pengingat, dan semua akses berbagi ke dokter untuk skrining ini " +
                        "akan dihapus permanen dari akun Anda. Tindakan ini tidak dapat dibatalkan."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    deleting = true
                    deleteError = null
                    scope.launch {
                        try {
                            container.screenings.delete(id)
                            onDeleted()
                        } catch (e: ApiException) {
                            deleteError = e.message
                            deleting = false
                        }
                    }
                }) { Text("Hapus permanen", color = DangerRed) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } },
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
