package com.example.healio.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.healio.AppContainer
import com.example.healio.data.SyncResult
import com.example.healio.domain.isVulnerableByAge
import com.example.healio.ui.history.formatTime
import com.example.healio.ui.screening.CheckRow
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(container: AppContainer) {
    val settings by container.settings.settings.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var kbVersion by remember { mutableStateOf<Int?>(null) }
    var serverUrl by remember { mutableStateOf("") }
    var birthYear by remember { mutableStateOf("") }
    var syncing by remember { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { kbVersion = container.knowledgeBase.current().version }
    LaunchedEffect(settings) {
        val s = settings ?: return@LaunchedEffect
        if (!initialized) {
            serverUrl = s.serverUrl
            birthYear = s.birthYear?.toString().orEmpty()
            initialized = true
        }
    }
    val s = settings ?: return

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Pengaturan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        SettingsCard("Profil skrining") {
            OutlinedTextField(
                value = birthYear,
                onValueChange = { v ->
                    birthYear = v.filter(Char::isDigit).take(4)
                    scope.launch { container.settings.setBirthYear(birthYear.toIntOrNull()?.takeIf { it in 1900..2100 }) }
                },
                label = { Text("Tahun lahir (opsional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (isVulnerableByAge(birthYear.toIntOrNull())) {
                Text("Usia Anda otomatis termasuk kelompok rentan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            CheckRow(
                checked = s.vulnerableManual,
                onChange = { v -> scope.launch { container.settings.setVulnerableManual(v) } },
                title = "Saya termasuk kelompok rentan",
                desc = "Hamil, penyakit kronis (diabetes, jantung, ginjal), atau daya tahan tubuh rendah. Dipakai sebagai nilai awal saat skrining.",
            )
        }

        SettingsCard("Pengingat cek ulang") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Kirim notifikasi cek ulang (T2: 12 jam, T3: 24 jam)", modifier = Modifier.weight(1f))
                Switch(checked = s.remindersEnabled, onCheckedChange = { v -> scope.launch { container.settings.setReminders(v) } })
            }
        }

        SettingsCard("Basis pengetahuan") {
            Text("Versi aktif di perangkat: v${kbVersion ?: "-"} (bekerja penuh secara offline)")
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                label = { Text("Alamat server Healio") },
                supportingText = { Text("Emulator: http://10.0.2.2:3000/ · Perangkat fisik: http://<IP-komputer>:3000/") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                enabled = !syncing && serverUrl.isNotBlank(),
                onClick = {
                    syncing = true
                    scope.launch {
                        container.settings.setServerUrl(serverUrl)
                        val msg = when (val r = container.knowledgeBase.sync(serverUrl)) {
                            is SyncResult.Updated -> "Diperbarui dari v${r.from} ke v${r.to}."
                            is SyncResult.UpToDate -> "Sudah versi terbaru (v${r.version})."
                            is SyncResult.Failed -> r.message
                        }
                        container.settings.setLastSync(msg)
                        kbVersion = container.knowledgeBase.current().version
                        syncing = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (syncing) "Menyinkronkan…" else "Sinkronkan sekarang") }
            s.lastSyncAt?.let {
                Text("Terakhir: ${formatTime(it)} — ${s.lastSyncMessage.orEmpty()}", style = MaterialTheme.typography.bodySmall)
            }
            Text(
                "Basis pengetahuan dari server hanya dipakai bila lolos pemeriksaan keselamatan red flag di perangkat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}
