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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.healio.AppContainer
import com.example.healio.data.AuthState
import com.example.healio.data.SyncResult
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.ProfileUpdateRequest
import com.example.healio.domain.isVulnerableByAge
import com.example.healio.ui.history.formatIso
import com.example.healio.ui.history.formatTime
import com.example.healio.ui.screening.CheckRow
import com.example.healio.ui.theme.DangerRed
import kotlinx.coroutines.launch

@Composable
fun AccountScreen(container: AppContainer) {
    val auth by container.auth.state.collectAsState(initial = null)
    val settings by container.settings.settings.collectAsState(initial = null)
    val user = (auth as? AuthState.SignedIn)?.session?.user ?: return
    val s = settings ?: return
    val scope = rememberCoroutineScope()

    var kbVersion by remember { mutableStateOf<Int?>(null) }
    var birthYear by remember(user.id) { mutableStateOf(user.tahunLahir?.toString().orEmpty()) }
    var profileBusy by remember { mutableStateOf(false) }
    var profileMessage by remember { mutableStateOf<String?>(null) }
    var profileError by remember { mutableStateOf<String?>(null) }
    var syncing by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var contactName by remember(s.emergencyContactName) { mutableStateOf(s.emergencyContactName.orEmpty()) }
    var contactPhone by remember(s.emergencyContactPhone) { mutableStateOf(s.emergencyContactPhone.orEmpty()) }
    var contactSavedMsg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { kbVersion = container.knowledgeBase.current().version }

    fun update(request: ProfileUpdateRequest, success: String) {
        profileBusy = true
        profileError = null
        profileMessage = null
        scope.launch {
            try {
                container.auth.updateProfile(request)
                profileMessage = success
            } catch (e: ApiException) {
                profileError = e.message
            } finally {
                profileBusy = false
            }
        }
    }

    val year = birthYear.toIntOrNull()
    val yearOk = year != null && year in 1900..java.time.Year.now().value

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Akun", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        SettingsCard(user.nama) {
            Text(user.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
            user.noHp?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text(
                "Persetujuan \"bukan alat diagnosis\" tercatat " + (user.disclaimerWaktu?.let { formatIso(it) } ?: "di akun Anda") + ".",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SettingsCard("Profil skrining") {
            val birthDate = user.tanggalLahir?.let {
                runCatching {
                    java.time.LocalDate.parse(it)
                        .format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.forLanguageTag("id-ID")))
                }.getOrNull()
            }
            // Akun yang mendaftar lewat aplikasi sudah punya tanggal lahir terverifikasi saat pendaftaran.
            if (birthDate != null) {
                Text("Tanggal lahir: $birthDate")
                user.jenisKelamin?.let { Text("Jenis kelamin: " + if (it == "L") "Laki-laki" else "Perempuan") }
            } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = birthYear,
                    onValueChange = { birthYear = it.filter(Char::isDigit).take(4) },
                    label = { Text("Tahun lahir") },
                    isError = birthYear.isNotEmpty() && !yearOk,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    enabled = !profileBusy && yearOk && year != user.tahunLahir,
                    onClick = { update(ProfileUpdateRequest(tahunLahir = year), "Tahun lahir disimpan.") },
                ) { Text("Simpan") }
            }
            if (isVulnerableByAge(user.tahunLahir)) {
                Text("Usia Anda otomatis termasuk kelompok rentan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            CheckRow(
                checked = user.kelompokRentanManual,
                onChange = { v ->
                    if (!profileBusy) update(ProfileUpdateRequest(kelompokRentanManual = v), "Status kelompok rentan disimpan.")
                },
                title = "Saya termasuk kelompok rentan",
                desc = "Hamil, penyakit kronis (diabetes, jantung, ginjal), atau daya tahan tubuh rendah. Dipakai sebagai nilai awal saat skrining.",
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pengingat cek ulang")
                    Text(
                        "Notifikasi setelah hasil disimpan (T2: 12 jam, T3: 24 jam).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = user.pengingatAktif,
                    enabled = !profileBusy,
                    onCheckedChange = { v ->
                        if (!v) container.reminders.cancelAll()
                        update(
                            ProfileUpdateRequest(pengingatAktif = v),
                            if (v) "Pengingat aktif untuk hasil berikutnya." else "Pengingat dimatikan.",
                        )
                    },
                )
            }
            profileMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
            profileError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }

        SettingsCard("Kontak darurat keluarga") {
            Text(
                "Disimpan lokal di perangkat untuk tombol Hubungi Keluarga pada layar darurat (S5).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = contactName,
                onValueChange = { contactName = it.take(50); contactSavedMsg = null },
                label = { Text("Nama kontak (mis. Ibu / Kakak)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = contactPhone,
                onValueChange = { contactPhone = it.filter { c -> c.isDigit() || c == '+' }.take(18); contactSavedMsg = null },
                label = { Text("Nomor telepon darurat") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    scope.launch {
                        container.settings.setEmergencyContact(contactName, contactPhone)
                        contactSavedMsg = if (contactPhone.isBlank()) "Kontak darurat dihapus." else "Kontak darurat disimpan."
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Simpan kontak darurat") }
            contactSavedMsg?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
        }

        SettingsCard("Basis pengetahuan") {
            Text("Versi di perangkat: v${kbVersion ?: "-"}. Skrining tetap berjalan tanpa internet.")
            Text(
                "Diperbarui otomatis dari server saat aplikasi dibuka dan di latar belakang. Versi baru hanya dipakai bila lolos pemeriksaan keselamatan tanda bahaya di perangkat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            s.lastSyncAt?.let {
                Text("Terakhir: ${formatTime(it)} — ${s.lastSyncMessage.orEmpty()}", style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(
                enabled = !syncing,
                onClick = {
                    syncing = true
                    scope.launch {
                        if (container.syncKnowledgeBase() is SyncResult.Updated) {
                            kbVersion = container.knowledgeBase.current().version
                        }
                        syncing = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (syncing) "Memeriksa…" else "Periksa pembaruan sekarang") }
            Text("Server: ${s.serverUrl}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        OutlinedButton(
            onClick = { confirmSignOut = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Keluar") }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Keluar dari akun?") },
            text = { Text("Riwayat tetap tersimpan di akun Anda. Pengingat cek ulang di perangkat ini dimatikan.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    scope.launch { container.signOut() }
                }) { Text("Keluar", color = DangerRed) }
            },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Batal") } },
        )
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
