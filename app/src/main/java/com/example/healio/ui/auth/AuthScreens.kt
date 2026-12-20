package com.example.healio.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.healio.AppContainer
import com.example.healio.BuildConfig
import com.example.healio.data.remote.ApiException
import com.example.healio.ui.screening.CheckRow
import com.example.healio.ui.start.FALLBACK_DISCLAIMER
import com.example.healio.ui.theme.DangerBg
import com.example.healio.ui.theme.DangerText
import com.example.healio.ui.theme.HealioTealLight
import com.example.healio.ui.theme.WarnBg
import com.example.healio.ui.theme.WarnText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID"))

/**
 * S2 — Halaman masuk/daftar pasien berbasis [AuthViewModel] (MVVM, ARCH-01):
 * Masuk (email/HP + sandi, lupa sandi), Daftar (formulir → OTP email → langsung masuk).
 */
@Composable
fun AuthFlow(container: AppContainer, signedOutMessage: String?, offline: Boolean) {
    val vm: AuthViewModel = viewModel(
        factory = viewModelFactory { initializer { AuthViewModel(container.authGateway) } }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.page != AuthPage.LANDING) {
        vm.onEvent(AuthEvent.Back)
    }

    when (state.page) {
        AuthPage.LANDING -> LandingScreen(
            container = container,
            signedOutMessage = signedOutMessage,
            offline = offline,
            onLogin = { vm.onEvent(AuthEvent.OpenPage(AuthPage.LOGIN)) },
            onRegister = { vm.onEvent(AuthEvent.OpenPage(AuthPage.REGISTER)) },
        )
        AuthPage.LOGIN -> LoginScreen(
            state = state,
            signedOutMessage = signedOutMessage,
            onEvent = vm::onEvent,
        )
        AuthPage.REGISTER -> RegisterScreen(
            container = container,
            state = state,
            onEvent = vm::onEvent,
        )
        AuthPage.REGISTER_OTP -> {
            if (state.registerChallenge != null) {
                RegisterOtpScreen(state = state, onEvent = vm::onEvent)
            } else {
                LaunchedEffect(Unit) { vm.onEvent(AuthEvent.OpenPage(AuthPage.REGISTER)) }
            }
        }
        AuthPage.FORGOT -> ForgotPasswordScreen(state = state, onEvent = vm::onEvent)
    }
}

// -------------------------------------------------------------------- S2

@Composable
private fun LandingScreen(
    container: AppContainer,
    signedOutMessage: String?,
    offline: Boolean,
    onLogin: () -> Unit,
    onRegister: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(40.dp))
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.MedicalServices, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(32.dp))
        }
        Text(
            "Selamat datang di Screna",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            "Masuk untuk menyimpan riwayat skrining di akun Anda dan membagikannya ke dokter bila Anda mengizinkan.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        signedOutMessage?.let { Notice(it) }
        if (offline) Notice("Tidak ada koneksi internet. Masuk dan daftar memerlukan koneksi ke server Screna.")
        Spacer(Modifier.height(12.dp))
        Button(onClick = onLogin, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Masuk") }
        OutlinedButton(onClick = onRegister, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Daftar akun baru") }
        Text(
            "Untuk dokter dan admin: gunakan portal web Screna.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (BuildConfig.DEBUG) {
            Spacer(Modifier.height(24.dp))
            ServerAddress(container)
        }
    }
}

// -------------------------------------------------------------------- Masuk

@Composable
private fun LoginScreen(
    state: AuthUiState,
    signedOutMessage: String?,
    onEvent: (AuthEvent) -> Unit,
) {
    val lockLeft = rememberSecondsUntilEpoch(state.lockedUntilEpochMs)
    val canSubmit = !state.busy && lockLeft == 0 && state.loginIdentitas.isNotBlank() && state.loginPassword.isNotEmpty()
    val notice = state.loginNotice ?: signedOutMessage

    AuthColumn(title = "Masuk", onBack = { onEvent(AuthEvent.Back) }) {
        notice?.let { Notice(it) }
        OutlinedTextField(
            value = state.loginIdentitas,
            onValueChange = { onEvent(AuthEvent.LoginIdentitasChanged(it)) },
            label = { Text("Email atau nomor HP") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        PasswordField(
            value = state.loginPassword,
            onChange = { onEvent(AuthEvent.LoginPasswordChanged(it)) },
            label = "Kata sandi",
            onDone = { onEvent(AuthEvent.SubmitLogin) },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { onEvent(AuthEvent.OpenPage(AuthPage.FORGOT)) }) { Text("Lupa kata sandi?") }
        }
        if (lockLeft > 0) {
            Alert("Terlalu banyak percobaan masuk yang gagal. Demi keamanan akun, coba lagi dalam ${formatClock(lockLeft)}.")
        }
        state.staffBlockedMessage?.let { Alert(it) }
        state.error?.let { ErrorText(it) }
        Button(
            onClick = { onEvent(AuthEvent.SubmitLogin) },
            enabled = canSubmit,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(
                when {
                    state.busy -> "Memproses…"
                    lockLeft > 0 -> "Coba lagi dalam ${formatClock(lockLeft)}"
                    else -> "Masuk"
                }
            )
        }
        TextButton(
            onClick = { onEvent(AuthEvent.OpenPage(AuthPage.REGISTER)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Belum punya akun? Daftar") }
    }
}

// -------------------------------------------------------------------- Daftar

@Composable
private fun RegisterScreen(
    container: AppContainer,
    state: AuthUiState,
    onEvent: (AuthEvent) -> Unit,
) {
    val form = state.registerForm
    val fieldErrors = state.fieldErrors
    var showPolicy by remember { mutableStateOf(false) }

    AuthColumn(title = "Daftar akun pasien", onBack = { onEvent(AuthEvent.Back) }) {
        Text("Semua kolom wajib diisi, kecuali nomor HP.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        FormField(
            value = form.nama,
            onChange = { v -> onEvent(AuthEvent.UpdateRegisterForm({ it.copy(nama = v.take(100)) }, "nama")) },
            label = "Nama lengkap",
            error = fieldErrors["nama"],
        )
        FormField(
            value = form.email,
            onChange = { v -> onEvent(AuthEvent.UpdateRegisterForm({ it.copy(email = v) }, "email")) },
            label = "Email",
            error = fieldErrors["email"],
            keyboard = KeyboardType.Email,
            supporting = "Kode verifikasi dikirim ke email ini.",
        )
        FormField(
            value = form.noHp,
            onChange = { v ->
                val clean = v.filter { c -> c.isDigit() || c in "+ -" }.take(20)
                onEvent(AuthEvent.UpdateRegisterForm({ it.copy(noHp = clean) }, "noHp"))
            },
            label = "Nomor HP (opsional)",
            error = fieldErrors["noHp"],
            keyboard = KeyboardType.Phone,
            supporting = "Bisa dipakai untuk masuk selain email.",
        )
        BirthDateField(form.tanggalLahir, fieldErrors["tanggalLahir"]) { v ->
            onEvent(AuthEvent.UpdateRegisterForm({ it.copy(tanggalLahir = v) }, "tanggalLahir"))
        }
        GenderField(form.jenisKelamin, fieldErrors["jenisKelamin"]) { v ->
            onEvent(AuthEvent.UpdateRegisterForm({ it.copy(jenisKelamin = v) }, "jenisKelamin"))
        }
        PasswordField(
            value = form.password,
            onChange = { v -> onEvent(AuthEvent.UpdateRegisterForm({ it.copy(password = v) }, "password")) },
            label = "Kata sandi",
            supporting = fieldErrors["password"] ?: AuthViewModel.PASSWORD_RULE_TEXT,
            isError = "password" in fieldErrors,
        )
        PasswordField(
            value = form.konfirmasi,
            onChange = { v -> onEvent(AuthEvent.UpdateRegisterForm({ it.copy(konfirmasi = v) }, "konfirmasiPassword")) },
            label = "Ulangi kata sandi",
            supporting = fieldErrors["konfirmasiPassword"],
            isError = "konfirmasiPassword" in fieldErrors,
            onDone = { onEvent(AuthEvent.SubmitRegisterStart) },
        )
        CheckRow(
            checked = form.agreed,
            onChange = { v -> onEvent(AuthEvent.UpdateRegisterForm({ it.copy(agreed = v) }, "persetujuan")) },
            title = "Saya menyetujui Kebijakan Privasi dan memahami Screna bukan alat diagnosis",
            desc = "Waktu persetujuan dicatat di akun Anda sesuai UU Pelindungan Data Pribadi.",
        )
        fieldErrors["persetujuan"]?.let { ErrorText(it) }
        TextButton(onClick = { showPolicy = true }) { Text("Baca kebijakan privasi dan disclaimer") }
        state.error?.let { ErrorText(it) }
        Button(
            onClick = { onEvent(AuthEvent.SubmitRegisterStart) },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(if (state.busy) "Mengirim kode…" else "Daftar") }
        TextButton(
            onClick = { onEvent(AuthEvent.OpenPage(AuthPage.LOGIN)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Sudah punya akun? Masuk") }
    }

    if (showPolicy) PolicyDialog(container) { showPolicy = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthDateField(value: String?, error: String?, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val label = value?.let { runCatching { LocalDate.parse(it).format(ID_DATE) }.getOrNull() } ?: ""
    Box {
        OutlinedTextField(
            value = label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Tanggal lahir") },
            isError = error != null,
            supportingText = { Text(error ?: "Dipakai untuk menilai kelompok usia rentan.") },
            trailingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            Modifier.matchParentSize().clickable(role = Role.Button, onClickLabel = "Pilih tanggal lahir") { open = true }
        )
    }
    if (open) {
        val today = LocalDate.now(ZoneOffset.UTC)
        val state = rememberDatePickerState(
            initialSelectedDateMillis = value?.let {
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
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(
                    enabled = state.selectedDateMillis != null,
                    onClick = {
                        state.selectedDateMillis?.let {
                            onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString())
                        }
                        open = false
                    },
                ) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Batal") } },
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun GenderField(value: String?, error: String?, onPick: (String) -> Unit) {
    Column {
        Text("Jenis kelamin", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Row(Modifier.selectableGroup()) {
            listOf("L" to "Laki-laki", "P" to "Perempuan").forEach { (code, text) ->
                Row(
                    Modifier.selectable(selected = value == code, role = Role.RadioButton, onClick = { onPick(code) })
                        .padding(end = 16.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = value == code, onClick = null)
                    Text(text, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
        error?.let { ErrorText(it) }
    }
}

@Composable
private fun PolicyDialog(container: AppContainer, onClose: () -> Unit) {
    var disclaimer by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        disclaimer = runCatching { container.knowledgeBase.current().disclaimer?.replace("Healio", "Screna") }.getOrNull()
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Kebijakan privasi & disclaimer") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Data yang kami simpan", fontWeight = FontWeight.Bold)
                Text(
                    "Nama, email, nomor HP (bila diisi), tanggal lahir, jenis kelamin, dan hasil skrining yang Anda pilih " +
                        "untuk disimpan. Kata sandi disimpan dalam bentuk hash, tidak pernah dalam teks asli."
                )
                Text("Untuk apa", fontWeight = FontWeight.Bold)
                Text(
                    "Menampilkan riwayat skrining Anda, menilai kelompok usia rentan, dan mengirim pengingat kontrol. " +
                        "Data tidak dijual dan tidak dibagikan ke pihak lain."
                )
                Text("Hak Anda", fontWeight = FontWeight.Bold)
                Text(
                    "Anda dapat menghapus hasil skrining kapan saja, dan hasil hanya dibagikan ke dokter yang Anda pilih " +
                        "selama waktu yang Anda tentukan. Akses dapat Anda cabut sebelum waktunya habis."
                )
                Text("Disclaimer", fontWeight = FontWeight.Bold)
                Text(disclaimer ?: FALLBACK_DISCLAIMER)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Tutup") } },
    )
}

// -------------------------------------------------------------------- OTP pendaftaran

@Composable
private fun RegisterOtpScreen(state: AuthUiState, onEvent: (AuthEvent) -> Unit) {
    val challenge = state.registerChallenge ?: return
    val resendLeft = rememberSecondsUntilEpoch(state.resendAvailableAtEpochMs)

    AuthColumn(title = "Verifikasi email", onBack = { onEvent(AuthEvent.Back) }) {
        Text(
            "Masukkan 6 digit kode yang kami kirim ke ${challenge.dikirimKe}. Kode berlaku 10 menit dan hanya bisa dipakai sekali.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DevCode(challenge.kodeUji)
        OtpField(
            value = state.registerOtpCode,
            onChange = { onEvent(AuthEvent.RegisterOtpChanged(it)) },
            onDone = { onEvent(AuthEvent.SubmitRegisterVerify) },
        )
        state.info?.let { Notice(it) }
        state.error?.let { ErrorText(it) }
        Button(
            onClick = { onEvent(AuthEvent.SubmitRegisterVerify) },
            enabled = !state.busy && state.registerOtpCode.length == 6,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(if (state.busy) "Memeriksa…" else "Verifikasi dan buat akun") }
        TextButton(
            onClick = { onEvent(AuthEvent.ResendRegisterOtp) },
            enabled = !state.busy && resendLeft == 0,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (resendLeft > 0) "Kirim ulang kode dalam ${formatClock(resendLeft)}" else "Kirim ulang kode") }
        TextButton(onClick = { onEvent(AuthEvent.Back) }, modifier = Modifier.fillMaxWidth()) {
            Text("Ubah data pendaftaran")
        }
    }
}

// -------------------------------------------------------------------- Lupa kata sandi

@Composable
private fun ForgotPasswordScreen(state: AuthUiState, onEvent: (AuthEvent) -> Unit) {
    val challenge = state.forgotChallenge
    val resendLeft = rememberSecondsUntilEpoch(state.resendAvailableAtEpochMs)

    AuthColumn(title = "Atur ulang kata sandi", onBack = { onEvent(AuthEvent.Back) }) {
        if (challenge == null) {
            Text(
                "Masukkan email atau nomor HP akun Anda. Kami akan mengirim kode verifikasi ke email akun tersebut.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FormField(
                value = state.forgotIdentitas,
                onChange = { onEvent(AuthEvent.ForgotIdentitasChanged(it)) },
                label = "Email atau nomor HP",
                error = null,
                keyboard = KeyboardType.Email,
                onDone = { onEvent(AuthEvent.SubmitForgotSend) },
            )
            state.error?.let { ErrorText(it) }
            Button(
                onClick = { onEvent(AuthEvent.SubmitForgotSend) },
                enabled = !state.busy && state.forgotIdentitas.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (state.busy) "Mengirim…" else "Kirim kode") }
        } else {
            Text(
                "Jika akun terdaftar, kode 6 digit sudah dikirim ke ${challenge.dikirimKe}. Kode berlaku 10 menit dan hanya bisa dipakai sekali.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DevCode(challenge.kodeUji)
            OtpField(state.forgotOtpCode, { onEvent(AuthEvent.ForgotOtpChanged(it)) })
            PasswordField(
                value = state.forgotNewPassword,
                onChange = { onEvent(AuthEvent.ForgotNewPasswordChanged(it)) },
                label = "Kata sandi baru",
                supporting = state.fieldErrors["passwordBaru"] ?: AuthViewModel.PASSWORD_RULE_TEXT,
                isError = "passwordBaru" in state.fieldErrors,
            )
            PasswordField(
                value = state.forgotConfirmPassword,
                onChange = { onEvent(AuthEvent.ForgotConfirmPasswordChanged(it)) },
                label = "Ulangi kata sandi baru",
                supporting = state.fieldErrors["konfirmasiPassword"],
                isError = "konfirmasiPassword" in state.fieldErrors,
                onDone = { onEvent(AuthEvent.SubmitForgotReset) },
            )
            state.info?.let { Notice(it) }
            state.error?.let { ErrorText(it) }
            Button(
                onClick = { onEvent(AuthEvent.SubmitForgotReset) },
                enabled = !state.busy && state.forgotOtpCode.length == 6 && state.forgotNewPassword.isNotEmpty() && state.forgotConfirmPassword.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (state.busy) "Menyimpan…" else "Simpan kata sandi baru") }
            TextButton(
                onClick = { onEvent(AuthEvent.ResendForgotOtp) },
                enabled = !state.busy && resendLeft == 0,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (resendLeft > 0) "Kirim ulang kode dalam ${formatClock(resendLeft)}" else "Kirim ulang kode") }
            TextButton(onClick = { onEvent(AuthEvent.ResetForgotChallenge) }, modifier = Modifier.fillMaxWidth()) {
                Text("Ganti email atau nomor HP")
            }
        }
    }
}

// -------------------------------------------------------------------- Persetujuan (akun lama)

@Composable
fun ConsentScreen(container: AppContainer, userName: String) {
    var agreed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var disclaimer by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        disclaimer = runCatching { container.knowledgeBase.current().disclaimer?.replace("Healio", "Screna") }.getOrNull()
    }

    AuthColumn(title = "Halo, $userName") {
        Text("Sebelum mulai, baca dan setujui pernyataan berikut.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(disclaimer ?: FALLBACK_DISCLAIMER)
        CheckRow(
            checked = agreed,
            onChange = { agreed = it },
            title = "Saya memahami bahwa Screna bukan alat diagnosis",
            desc = "Dalam keadaan darurat saya akan segera ke IGD atau menghubungi 119.",
        )
        error?.let { ErrorText(it) }
        Button(
            enabled = agreed && !busy,
            onClick = {
                busy = true
                error = null
                scope.launch {
                    try {
                        container.authGateway.acceptDisclaimer()
                    } catch (e: ApiException) {
                        error = e.message
                    } finally {
                        busy = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(if (busy) "Menyimpan…" else "Setuju dan lanjutkan") }
        TextButton(onClick = { scope.launch { container.signOut() } }, modifier = Modifier.fillMaxWidth()) { Text("Keluar") }
    }
}

// -------------------------------------------------------------------- komponen

@Composable
private fun AuthColumn(title: String, onBack: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.padding(start = 0.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
        } else {
            Spacer(Modifier.height(24.dp))
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        content()
    }
}

@Composable
private fun FormField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    error: String?,
    keyboard: KeyboardType = KeyboardType.Text,
    supporting: String? = null,
    onDone: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = (error ?: supporting)?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = if (onDone != null) ImeAction.Done else ImeAction.Next),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PasswordField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    supporting: String? = null,
    isError: Boolean = false,
    onDone: (() -> Unit)? = null,
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        supportingText = supporting?.let { { Text(it) } },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = if (onDone != null) ImeAction.Done else ImeAction.Next),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        trailingIcon = { TextButton(onClick = { visible = !visible }) { Text(if (visible) "Sembunyikan" else "Lihat") } },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun OtpField(value: String, onChange: (String) -> Unit, onDone: (() -> Unit)? = null) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(6)) },
        label = { Text("Kode verifikasi (6 digit)") },
        singleLine = true,
        textStyle = MaterialTheme.typography.headlineSmall,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DevCode(kode: String?) {
    if (kode == null) return
    Surface(color = HealioTealLight, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("Mode pengembangan", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Server belum terhubung ke layanan email. Kode Anda: $kode", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Detik tersisa sampai [untilEpochMs] (System.currentTimeMillis), bertahan lintas navigasi & rotasi. */
@Composable
private fun rememberSecondsUntilEpoch(untilEpochMs: Long): Int {
    fun left() = ((untilEpochMs - System.currentTimeMillis() + 999) / 1000).toInt().coerceAtLeast(0)
    var seconds by remember(untilEpochMs) { mutableIntStateOf(left()) }
    LaunchedEffect(untilEpochMs) {
        while (true) {
            seconds = left()
            if (seconds == 0) break
            delay(1000)
        }
    }
    return seconds
}

private fun formatClock(seconds: Int) = "%d:%02d".format(seconds / 60, seconds % 60)

@Composable
private fun ErrorText(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun Alert(message: String) {
    Surface(color = DangerBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Text(
            message,
            color = DangerText,
            modifier = Modifier.padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun Notice(message: String) {
    Surface(color = WarnBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Text(message, color = WarnText, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ServerAddress(container: AppContainer) {
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    var open by rememberSaveable { mutableStateOf(false) }
    var url by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val current = settings?.serverUrl ?: return
    val value = url ?: current

    TextButton(onClick = { open = !open }, modifier = Modifier.fillMaxWidth()) {
        Text(if (open) "Tutup pengaturan server" else "Server: $current", style = MaterialTheme.typography.bodySmall)
    }
    if (open) {
        OutlinedTextField(
            value = value,
            onValueChange = { url = it },
            label = { Text("Alamat server Screna") },
            supportingText = { Text("Emulator: http://10.0.2.2:3000/ · Perangkat fisik: http://<IP-komputer>:3000/") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            enabled = value.isNotBlank() && value.trim() != current,
            onClick = {
                scope.launch {
                    container.settings.setServerUrl(value)
                    url = null
                    open = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Simpan alamat server") }
    }
}
