package com.example.healio.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.AppContainer
import com.example.healio.data.AuthState
import com.example.healio.data.SyncResult
import com.example.healio.data.ThemeMode
import com.example.healio.domain.isVulnerableByAge
import com.example.healio.ui.history.formatIso
import com.example.healio.ui.history.formatTime
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.HealioTealLight
import com.example.healio.ui.theme.WarnBg
import com.example.healio.ui.theme.WarnText
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PROFILE_DATE_FMT = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID"))

/**
 * Tab Profil & Data Diri (hub untuk Edit Profil, Pengaturan Aplikasi, Privasi UU PDP, dan Logout).
 */
@Composable
fun AccountScreen(
    container: AppContainer,
    vm: ProfileViewModel,
    onOpenEditProfile: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onOpenEmergencyContact: () -> Unit,
    onOpenActiveShares: () -> Unit,
    onOpenPolicy: () -> Unit,
    onOpenDeleteAccount: () -> Unit,
) {
    val auth by container.auth.state.collectAsStateWithLifecycle(initialValue = null)
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val state by vm.uiState.collectAsStateWithLifecycle()
    val user = (auth as? AuthState.SignedIn)?.session?.user ?: return
    val s = settings ?: return
    val scope = rememberCoroutineScope()

    var kbVersion by remember { mutableStateOf<Int?>(null) }
    var syncingKb by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { kbVersion = container.knowledgeBase.current().version }

    val formattedBirthDate = user.tanggalLahir?.let {
        runCatching { LocalDate.parse(it).format(PROFILE_DATE_FMT) }.getOrNull()
    }
    val genderText = when (user.jenisKelamin) {
        "L" -> "Laki-laki"
        "P" -> "Perempuan"
        else -> "Belum diisi"
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Profil & Pengaturan",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )

        // 1. Kartu Data Diri Pasien
        SettingsCard(user.nama) {
            Text(user.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("No. HP: ${user.noHp?.takeIf { it.isNotBlank() } ?: "Belum diisi"}", style = MaterialTheme.typography.bodySmall)
            Text(
                "Tanggal lahir: ${formattedBirthDate ?: (user.tahunLahir?.toString() ?: "Belum diisi")} · Jenis kelamin: $genderText",
                style = MaterialTheme.typography.bodySmall,
            )
            if (user.kelompokRentanManual || isVulnerableByAge(user.tahunLahir)) {
                Surface(color = HealioTealLight, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Status: Termasuk kelompok rentan (otomatis diterapkan ke F02 saat skrining).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            Text(
                "Persetujuan UU PDP tercatat ${user.disclaimerWaktu?.let { formatIso(it) } ?: "di akun Anda"}.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onOpenEditProfile, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Edit, contentDescription = null)
                Text("  Edit Profil", fontWeight = FontWeight.SemiBold)
            }
        }

        // 2. Pengaturan Aplikasi (Swimlane 3)
        SettingsCard("Pengaturan Aplikasi") {
            MenuRow(
                icon = Icons.Filled.Notifications,
                title = "Pengaturan Notifikasi",
                subtitle = "Pengingat cek ulang T2/T3 & catatan ahli pakar",
                onClick = onOpenNotificationSettings,
            )
            HorizontalDivider()
            MenuRow(
                icon = Icons.Filled.Lock,
                title = "Ubah Kata Sandi",
                subtitle = "Verifikasi sandi lama & cabut sesi perangkat lain",
                onClick = onOpenChangePassword,
            )
            HorizontalDivider()
            MenuRow(
                icon = Icons.Filled.ContactPhone,
                title = "Kontak Darurat Keluarga",
                subtitle = s.emergencyContactPhone?.let { "${s.emergencyContactName ?: "Keluarga"} · $it" }
                    ?: "Belum diatur (untuk tombol Hubungi Keluarga di S5)",
                onClick = onOpenEmergencyContact,
            )
            HorizontalDivider()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("Tampilan Aplikasi", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Pilih mode terang, gelap, atau ikuti pengaturan perangkat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = s.themeMode == mode,
                            onClick = { scope.launch { container.settings.setThemeMode(mode) } },
                            label = { Text(mode.label) },
                        )
                    }
                }
            }
        }

        // 3. Privasi & Data UU PDP (Swimlane 4)
        SettingsCard("Privasi & Data (UU PDP)") {
            MenuRow(
                icon = Icons.Filled.Share,
                title = "Daftar Izin Berbagi Aktif",
                subtitle = "Lihat & cabut akses ahli pakar satuan atau sekaligus",
                onClick = onOpenActiveShares,
            )
            HorizontalDivider()
            MenuRow(
                icon = Icons.Filled.Description,
                title = "Disclaimer & Kebijakan Privasi",
                subtitle = "Tinjau ketentuan pelindungan data & batasan klinis",
                onClick = onOpenPolicy,
            )
            HorizontalDivider()
            MenuRow(
                icon = Icons.Filled.DeleteForever,
                title = "Hapus Akun (Right to Erasure)",
                subtitle = "Hapus akun permanen & anonimisasi statistik agregat",
                tint = DangerRed,
                onClick = onOpenDeleteAccount,
            )
        }

        // 4. Basis Pengetahuan (Offline-first + Cek Keselamatan K9)
        SettingsCard("Basis Pengetahuan") {
            Text("Versi di perangkat: v${kbVersion ?: "-"}. Skrining tetap berjalan tanpa internet.", style = MaterialTheme.typography.bodySmall)
            s.lastSyncAt?.let {
                Text("Terakhir: ${formatTime(it)} — ${s.lastSyncMessage.orEmpty()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(
                enabled = !syncingKb,
                onClick = {
                    syncingKb = true
                    scope.launch {
                        if (container.syncKnowledgeBase() is SyncResult.Updated) {
                            kbVersion = container.knowledgeBase.current().version
                        }
                        syncingKb = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (syncingKb) "Memeriksa…" else "Periksa pembaruan KB sekarang") }
            Text("Server: ${s.serverUrl}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (state.pendingSyncCount > 0) {
            Surface(color = WarnBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Ada ${state.pendingSyncCount} sesi skrining lokal belum tersinkron ke server.",
                    color = WarnText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        OutlinedButton(
            onClick = { vm.onEvent(ProfileEvent.RequestLogout) },
            enabled = !state.busy,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) { Text(if (state.busy) "Memproses…" else "Keluar dari Akun") }
    }

    // Dialog Logout — Cek Pending Sync sesuai diagram!
    when (state.logoutDialog) {
        LogoutDialogMode.NONE -> Unit
        LogoutDialogMode.PENDING_SYNC_WARNING -> {
            AlertDialog(
                onDismissRequest = { vm.onEvent(ProfileEvent.DismissLogoutDialog) },
                title = { Text("Ada data belum tersinkron") },
                text = {
                    Text(
                        "Terdapat ${state.pendingSyncCount} sesi skrining lokal yang belum terkirim ke server. " +
                            "Jika keluar tanpa sinkronisasi, data lokal di perangkat ini akan dihapus demi keamanan privasi."
                    )
                },
                confirmButton = {
                    Button(onClick = { vm.onEvent(ProfileEvent.SyncAndLogout) }) {
                        Text("Sinkronkan & Keluar")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { vm.onEvent(ProfileEvent.DismissLogoutDialog) }) { Text("Batal") }
                        TextButton(onClick = { vm.onEvent(ProfileEvent.ConfirmLogoutNow) }) {
                            Text("Tetap Keluar", color = DangerRed)
                        }
                    }
                },
            )
        }
        LogoutDialogMode.STANDARD_CONFIRM -> {
            AlertDialog(
                onDismissRequest = { vm.onEvent(ProfileEvent.DismissLogoutDialog) },
                title = { Text("Keluar dari akun?") },
                text = {
                    Text(
                        "Token sesi dan cache sensitif di perangkat ini akan dihapus, serta pengingat cek ulang dimatikan. " +
                            "Riwayat yang sudah tersinkron tetap aman di akun server Anda."
                    )
                },
                confirmButton = {
                    TextButton(onClick = { vm.onEvent(ProfileEvent.ConfirmLogoutNow) }) {
                        Text("Keluar", color = DangerRed)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { vm.onEvent(ProfileEvent.DismissLogoutDialog) }) { Text("Batal") }
                },
            )
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = if (tint == DangerRed) DangerRed else MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SettingsCard(title: String, content: @Composable () -> Unit) {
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
