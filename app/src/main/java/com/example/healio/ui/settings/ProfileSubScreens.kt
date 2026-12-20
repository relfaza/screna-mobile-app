package com.example.healio.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.AppContainer
import com.example.healio.data.AuthState
import com.example.healio.ui.history.describeSharedData
import com.example.healio.ui.history.formatIso
import com.example.healio.ui.screening.CheckRow
import com.example.healio.ui.start.FALLBACK_DISCLAIMER
import com.example.healio.ui.theme.DangerBg
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.DangerText
import com.example.healio.ui.theme.HealioTealLight
import com.example.healio.ui.theme.WarnBg
import com.example.healio.ui.theme.WarnText
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val EDIT_DATE_FMT = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID"))

@Composable
private fun SettingsSubPage(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
        }
        content()
    }
}

/** Form Edit Profil (`profile/edit`): Nama, No. HP, Tanggal Lahir (≤ hari ini), Jenis Kelamin, F02. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    container: AppContainer,
    vm: ProfileViewModel,
    onBack: () -> Unit,
) {
    val auth by container.auth.state.collectAsStateWithLifecycle(initialValue = null)
    val user = (auth as? AuthState.SignedIn)?.session?.user ?: return
    val state by vm.uiState.collectAsStateWithLifecycle()

    DisposableEffect(Unit) { onDispose { vm.onEvent(ProfileEvent.ClearFeedback) } }

    var nama by rememberSaveable(user.id) { mutableStateOf(user.nama) }
    var noHp by rememberSaveable(user.id) { mutableStateOf(user.noHp.orEmpty()) }
    var tanggalLahir by rememberSaveable(user.id) { mutableStateOf(user.tanggalLahir) }
    var jenisKelamin by rememberSaveable(user.id) { mutableStateOf(user.jenisKelamin) }
    var vulnerableManual by rememberSaveable(user.id) { mutableStateOf(user.kelompokRentanManual) }
    var openPicker by remember { mutableStateOf(false) }

    val formattedDate = tanggalLahir?.let { runCatching { LocalDate.parse(it).format(EDIT_DATE_FMT) }.getOrNull() }.orEmpty()

    SettingsSubPage(title = "Edit Profil", onBack = onBack) {
        OutlinedTextField(
            value = nama,
            onValueChange = { nama = it.take(100) },
            label = { Text("Nama lengkap") },
            isError = "nama" in state.fieldErrors,
            supportingText = state.fieldErrors["nama"]?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = noHp,
            onValueChange = { noHp = it.filter { c -> c.isDigit() || c in "+ -" }.take(20) },
            label = { Text("Nomor HP (opsional)") },
            isError = "noHp" in state.fieldErrors,
            supportingText = state.fieldErrors["noHp"]?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Box {
            OutlinedTextField(
                value = formattedDate,
                onValueChange = {},
                readOnly = true,
                label = { Text("Tanggal lahir") },
                isError = "tanggalLahir" in state.fieldErrors,
                supportingText = { Text(state.fieldErrors["tanggalLahir"] ?: "Memengaruhi penilaian otomatis kelompok usia rentan (F02).") },
                trailingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
            )
            Box(Modifier.matchParentSize().clickable(role = Role.Button, onClickLabel = "Pilih tanggal lahir") { openPicker = true })
        }

        Column {
            Text("Jenis kelamin", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Row(Modifier.selectableGroup()) {
                listOf("L" to "Laki-laki", "P" to "Perempuan").forEach { (code, label) ->
                    Row(
                        Modifier.selectable(selected = jenisKelamin == code, role = Role.RadioButton, onClick = { jenisKelamin = code })
                            .padding(end = 16.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = jenisKelamin == code, onClick = null)
                        Text(label, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
            state.fieldErrors["jenisKelamin"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }

        CheckRow(
            checked = vulnerableManual,
            onChange = { vulnerableManual = it },
            title = "Saya termasuk kelompok rentan (F02)",
            desc = "Hamil, penyakit kronis (diabetes, jantung, ginjal), atau imunokompromais.",
        )

        state.message?.let {
            Surface(color = HealioTealLight, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Button(
            onClick = {
                vm.onEvent(
                    ProfileEvent.SubmitEditProfile(
                        nama = nama,
                        noHp = noHp,
                        tanggalLahir = tanggalLahir,
                        jenisKelamin = jenisKelamin,
                        kelompokRentanManual = vulnerableManual,
                    )
                )
            },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(if (state.busy) "Menyimpan…" else "Simpan Perubahan") }
    }

    if (openPicker) {
        val today = LocalDate.now(ZoneOffset.UTC)
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = tanggalLahir?.let {
                runCatching { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull()
            },
            yearRange = 1900..today.year,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isAfter(today)
                override fun isSelectableYear(year: Int) = year in 1900..today.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { openPicker = false },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedDateMillis != null,
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            tanggalLahir = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()
                        }
                        openPicker = false
                    },
                ) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { openPicker = false }) { Text("Batal") } },
        ) { DatePicker(state = pickerState) }
    }
}

/** Pengaturan Notifikasi (`settings/notifications`): Follow-Up T2/T3 & Catatan Ahli Pakar. */
@Composable
fun NotificationSettingsScreen(
    container: AppContainer,
    vm: ProfileViewModel,
    onBack: () -> Unit,
) {
    val auth by container.auth.state.collectAsStateWithLifecycle(initialValue = null)
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val user = (auth as? AuthState.SignedIn)?.session?.user ?: return
    val s = settings ?: return
    val state by vm.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var osNotifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> osNotifGranted = granted }

    DisposableEffect(Unit) { onDispose { vm.onEvent(ProfileEvent.ClearFeedback) } }

    SettingsSubPage(title = "Pengaturan Notifikasi", onBack = onBack) {
        if (!osNotifGranted && Build.VERSION.SDK_INT >= 33) {
            Surface(color = WarnBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Izin notifikasi sistem belum aktif. Izinkan agar pengingat cek ulang & catatan dokter dapat tampil.",
                        color = WarnText,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("Izinkan")
                    }
                }
            }
        }
        SettingsCard("Preferensi Notifikasi") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pengingat cek ulang (Follow-Up)", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Notifikasi pemantauan setelah skrining: T2 (12 jam) dan T3 (24 jam).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = user.pengingatAktif,
                    enabled = !state.busy,
                    onCheckedChange = { enabled ->
                        if (enabled && !osNotifGranted && Build.VERSION.SDK_INT >= 33) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        vm.onEvent(ProfileEvent.ToggleFollowUpReminder(enabled))
                    },
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Notifikasi catatan ahli pakar", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Beri tahu saat dokter menulis catatan tindak lanjut pada hasil yang Anda bagikan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = s.expertNoteNotifEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !osNotifGranted && Build.VERSION.SDK_INT >= 33) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        scope.launch { container.settings.setExpertNoteNotifEnabled(enabled) }
                    },
                )
            }
        }
        state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    }
}

/** Ubah Kata Sandi (`settings/password`): sandi lama + sandi baru (≥ 8 huruf+angka) + konfirmasi. */
@Composable
fun ChangePasswordScreen(
    vm: ProfileViewModel,
    onBack: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var oldPw by rememberSaveable { mutableStateOf("") }
    var newPw by rememberSaveable { mutableStateOf("") }
    var confirmPw by rememberSaveable { mutableStateOf("") }

    DisposableEffect(Unit) { onDispose { vm.onEvent(ProfileEvent.ClearFeedback) } }
    LaunchedEffect(state.passwordUpdated) {
        if (state.passwordUpdated) {
            oldPw = ""
            newPw = ""
            confirmPw = ""
        }
    }

    SettingsSubPage(title = "Ubah Kata Sandi", onBack = onBack) {
        Text(
            "Kata sandi baru minimal 8 karakter berisi huruf dan angka. Setelah berhasil, seluruh sesi di perangkat lain akan dicabut.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SecretInput(oldPw, { oldPw = it }, "Kata sandi lama", state.fieldErrors["passwordLama"])
        SecretInput(newPw, { newPw = it }, "Kata sandi baru", state.fieldErrors["passwordBaru"] ?: "Minimal 8 karakter, huruf dan angka.")
        SecretInput(confirmPw, { confirmPw = it }, "Ulangi kata sandi baru", state.fieldErrors["konfirmasiPassword"])

        state.message?.let {
            Surface(color = HealioTealLight, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Button(
            onClick = { vm.onEvent(ProfileEvent.SubmitChangePassword(oldPw, newPw, confirmPw)) },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(if (state.busy) "Menyimpan…" else "Simpan Kata Sandi Baru") }
    }
}

/** Kontak Darurat Keluarga (`settings/emergency_contact`): disimpan lokal untuk tombol Hubungi Keluarga di S5. */
@Composable
fun EmergencyContactScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val s = settings ?: return
    val scope = rememberCoroutineScope()

    var name by rememberSaveable(s.emergencyContactName) { mutableStateOf(s.emergencyContactName.orEmpty()) }
    var phone by rememberSaveable(s.emergencyContactPhone) { mutableStateOf(s.emergencyContactPhone.orEmpty()) }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    SettingsSubPage(title = "Kontak Darurat Keluarga", onBack = onBack) {
        Text(
            "Disimpan lokal di perangkat Anda (tanpa izin baca kontak) agar tombol Hubungi Keluarga di layar darurat S5 dapat langsung membuka dialer.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(60); savedMsg = null },
            label = { Text("Nama kontak (mis. Ibu / Kakak)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }.take(20); savedMsg = null },
            label = { Text("Nomor telepon darurat") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        savedMsg?.let {
            Surface(color = HealioTealLight, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }
        Button(
            onClick = {
                scope.launch {
                    container.settings.setEmergencyContact(name, phone)
                    savedMsg = if (phone.isBlank()) "Kontak darurat dihapus." else "Kontak darurat berhasil disimpan."
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Simpan Kontak Darurat") }
    }
}

/** Daftar Izin Berbagi Aktif (`privacy/shares`): cabut satuan atau cabut semua token sekaligus. */
@Composable
fun ActiveSharesScreen(
    vm: ProfileViewModel,
    onBack: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var confirmRevokeAll by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.onEvent(ProfileEvent.LoadActiveShares) }
    DisposableEffect(Unit) { onDispose { vm.onEvent(ProfileEvent.ClearFeedback) } }

    SettingsSubPage(title = "Izin Berbagi Aktif", onBack = onBack) {
        Text(
            "Anda memegang kendali penuh atas akses data kesehatan Anda. Cabut akses satuan atau hentikan semua akses aktif sekaligus.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.message?.let {
            Surface(color = HealioTealLight, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        if (state.loadingShares) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.activeShares.isEmpty()) {
            SettingsCard("Tidak ada akses aktif") {
                Text(
                    "Saat ini tidak ada ahli pakar yang memiliki akses aktif ke hasil skrining Anda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            state.activeShares.forEach { share ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(share.doctorName ?: "Ahli Pakar (Kode ${share.token})", fontWeight = FontWeight.Bold)
                        Text("Data: ${describeSharedData(share.options)}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Aktif hingga ${formatIso(share.expiresAt)} · Dibuka ${share.openCount} kali",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = { vm.onEvent(ProfileEvent.RevokeShare(share.id)) },
                            enabled = !state.busy,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Cabut akses ini") }
                    }
                }
            }

            Button(
                onClick = { confirmRevokeAll = true },
                enabled = !state.busy,
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Cabut Semua Akses Aktif (${state.activeShares.size})") }
        }
    }

    if (confirmRevokeAll) {
        AlertDialog(
            onDismissRequest = { confirmRevokeAll = false },
            title = { Text("Cabut semua akses aktif?") },
            text = { Text("Seluruh ${state.activeShares.size} token berbagi aktif akan segera dicabut. Dokter tidak akan bisa lagi membuka ringkasan Anda.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmRevokeAll = false
                    vm.onEvent(ProfileEvent.RevokeAllShares)
                }) { Text("Cabut semua", color = DangerRed) }
            },
            dismissButton = { TextButton(onClick = { confirmRevokeAll = false }) { Text("Batal") } },
        )
    }
}

/** Tinjau Disclaimer & Kebijakan Privasi (`privacy/policy`). */
@Composable
fun PolicyPrivacyScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val auth by container.auth.state.collectAsStateWithLifecycle(initialValue = null)
    val user = (auth as? AuthState.SignedIn)?.session?.user
    var disclaimer by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { disclaimer = runCatching { container.knowledgeBase.current().disclaimer?.replace("Healio", "Screna") }.getOrNull() }

    SettingsSubPage(title = "Disclaimer & Kebijakan Privasi", onBack = onBack) {
        SettingsCard("Disclaimer Klinis") {
            Text(disclaimer ?: FALLBACK_DISCLAIMER)
            Text(
                "Screna tidak memberikan diagnosis medis pasti dan tidak merekomendasikan obat atau dosis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SettingsCard("Pelindungan Data Pribadi (UU No. 27/2022)") {
            Text("• Data yang disimpan: profil dasar (nama, email, no. HP opsional, tanggal lahir, jenis kelamin) dan hasil skrining yang Anda setujui.")
            Text("• Keamanan: kata sandi di-hash, token sesi disimpan terenkripsi di Android Keystore, dan aksi penting dicatat di log audit.")
            Text("• Kendali penuh: Anda dapat mencabut izin berbagi dokter seketika, menghapus riwayat, atau menghapus akun permanen kapan saja.")
            user?.disclaimerWaktu?.let {
                Text(
                    "Persetujuan Anda tercatat pada: ${formatIso(it)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** Hapus Akun — Right to Erasure UU PDP (`privacy/delete_account`). */
@Composable
fun DeleteAccountScreen(
    vm: ProfileViewModel,
    onBack: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var password by rememberSaveable { mutableStateOf("") }
    var confirmed by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) { onDispose { vm.onEvent(ProfileEvent.ClearFeedback) } }

    SettingsSubPage(title = "Hapus Akun", onBack = onBack) {
        Surface(color = DangerBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = DangerText)
                    Text("Tindakan Permanen (UU PDP)", fontWeight = FontWeight.Bold, color = DangerText)
                }
                Text(
                    "Akun Anda, token sesi, seluruh izin berbagi aktif, dan identitas pribadi akan dihapus permanen. " +
                        "Data statistik agregat yang dianonimkan dapat dipertahankan tanpa identitas Anda.",
                    color = DangerText,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        SecretInput(password, { password = it }, "Konfirmasi kata sandi Anda", state.fieldErrors["password"])

        CheckRow(
            checked = confirmed,
            onChange = { confirmed = it },
            title = "Saya memahami penghapusan akun bersifat permanen dan tidak dapat dibatalkan",
            desc = "Saya meminta penghapusan data pribadi sesuai hak subjek data (UU PDP).",
        )
        state.fieldErrors["confirm"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Button(
            onClick = { vm.onEvent(ProfileEvent.SubmitDeleteAccount(password, confirmed)) },
            enabled = !state.busy,
            colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(if (state.busy) "Menghapus akun…" else "Hapus Akun Permanen") }
    }
}

@Composable
private fun SecretInput(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    supportingOrError: String?,
) {
    var visible by remember { mutableStateOf(false) }
    val isErr = supportingOrError != null && !supportingOrError.startsWith("Minimal 8")
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        isError = isErr,
        supportingText = supportingOrError?.let { { Text(it) } },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = { TextButton(onClick = { visible = !visible }) { Text(if (visible) "Sembunyikan" else "Lihat") } },
        modifier = Modifier.fillMaxWidth(),
    )
}
