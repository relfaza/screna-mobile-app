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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.healio.data.StoredScreening
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.ui.result.Chip
import com.example.healio.ui.result.ResultContent
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.WarnBg
import com.example.healio.ui.theme.WarnText
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dateFormat = SimpleDateFormat("d MMM yyyy, HH.mm", Locale.forLanguageTag("id-ID"))
fun formatTime(ms: Long): String = dateFormat.format(Date(ms))

fun triageChipColors(code: String): Pair<Color, Color> = when (code) {
    "T1" -> Color(0xFFFDECEA) to Color(0xFFC62828)
    "T2" -> Color(0xFFFFF4E0) to Color(0xFFB26A00)
    else -> Color(0xFFE8F5E9) to Color(0xFF2E7D32)
}

@Composable
fun HistoryScreen(container: AppContainer, onOpen: (Long) -> Unit, onNewScreening: () -> Unit) {
    val items by container.screenings.observeHistory().collectAsState(initial = null)
    val now = remember { System.currentTimeMillis() }

    when (val list = items) {
        null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        else -> LazyColumn(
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
            list.filter { it.nextCheckAt != null && it.nextCheckAt <= now && it.triageCode != "T1" }.take(3).forEach { due ->
                item(key = "due-${due.id}") {
                    Card(colors = CardDefaults.cardColors(containerColor = WarnBg), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("⏰ Waktunya cek ulang keluhan ${due.complaintLabel} (${formatTime(due.createdAt)}). Apakah membaik?", color = WarnText)
                            TextButton(onClick = onNewScreening) { Text("Skrining ulang") }
                        }
                    }
                }
            }
            if (list.isEmpty()) {
                item {
                    Text(
                        "Belum ada hasil skrining tersimpan di perangkat ini.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
            items(list, key = { it.id }) { s ->
                val (bg, fg) = triageChipColors(s.triageCode)
                Card(
                    onClick = { onOpen(s.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(s.complaintLabel, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Chip(s.triageCode, container = bg, color = fg)
                        }
                        Text(s.triageName, style = MaterialTheme.typography.labelLarge, color = fg)
                        Text(
                            formatTime(s.createdAt) + " · " +
                                if (s.isRedFlag) "Tanda bahaya" else (s.primaryDiseaseName ?: "Tidak teridentifikasi spesifik"),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (s.isRedFlag) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        s.nextCheckAt?.let {
                            Text("Cek ulang: ${formatTime(it)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryDetailScreen(container: AppContainer, id: Long, onDeleted: () -> Unit) {
    var stored by remember { mutableStateOf<StoredScreening?>(null) }
    var kb by remember { mutableStateOf<KnowledgeBase?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(id) {
        kb = container.knowledgeBase.current()
        stored = container.screenings.get(id)
        loaded = true
    }

    if (!loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val s = stored
    if (s == null) {
        Text("Data skrining tidak ditemukan.", modifier = Modifier.padding(16.dp))
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(s.entity.complaintLabel, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "${formatTime(s.entity.createdAt)} · selesai dalam ${s.entity.durationSeconds} detik" +
                (s.entity.nextCheckAt?.let { " · cek ulang ${formatTime(it)}" } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ResultContent(s.result, kb, s.answers)
        OutlinedButton(
            onClick = { confirmDelete = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Hapus data skrining ini") }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus data skrining?") },
            text = { Text("Jawaban, hasil, jejak penalaran, dan pengingat untuk skrining ini akan dihapus permanen dari perangkat.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        container.screenings.delete(id)
                        onDeleted()
                    }
                }) { Text("Hapus", color = DangerRed) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } },
        )
    }
}
