package com.example.healio.ui.auth

import android.os.SystemClock
import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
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
import androidx.compose.foundation.background
import com.example.healio.AppContainer
import com.example.healio.BuildConfig
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.OtpChallengeDto
import com.example.healio.data.remote.RegisterStartRequest
import com.example.healio.ui.screening.CheckRow
import com.example.healio.ui.start.FALLBACK_DISCLAIMER
import com.example.healio.ui.theme.DangerBg
import com.example.healio.ui.theme.DangerRed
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

private enum class AuthPage { LANDING, LOGIN, REGISTER, REGISTER_OTP, FORGOT }

private val PASSWORD_RULE = "Minimal 8 karakter, berisi huruf dan angka."
private fun passwordOk(pw: String) = pw.length >= 8 && pw.any(Char::isLetter) && pw.any(Char::isDigit)

/** OTP terkirim, disimpan agar layar OTP bertahan saat layar diputar. */
private val ChallengeSaver = listSaver<OtpChallengeDto?, Any>(
    save = { c -> if (c == null) emptyList() else listOf(c.ref, c.dikirimKe, c.kedaluwarsa, c.kirimUlangDetik, c.kodeUji ?: "") },
    restore = { l ->
        if (l.isEmpty()) null
        else OtpChallengeDto(l[0] as String, l[1] as String, l[2] as String, l[3] as Int, (l[4] as String).ifEmpty { null })
    },
)

/**
 * S2 — halaman masuk/daftar pasien beserta alurnya:
 * masuk (email/HP + sandi, lupa sandi), daftar (formulir → OTP email → akun dibuat & langsung masuk).
 */
@Composable
fun AuthFlow(container: AppContainer, signedOutMessage: String?, offline: Boolean) {
    var page by rememberSaveable { mutableStateOf(AuthPage.LANDING) }
    var loginNotice by rememberSaveable { mutableStateOf<String?>(null) }
    var challenge by rememberSaveable(stateSaver = ChallengeSaver) { mutableStateOf<OtpChallengeDto?>(null) }
    val form = rememberSaveable(saver = RegisterForm.Saver) { RegisterForm() }

    BackHandler(enabled = page != AuthPage.LANDING) {
        page = when (page) {
            AuthPage.REGISTER_OTP -> AuthPage.REGISTER
            AuthPage.FORGOT -> AuthPage.LOGIN
            else -> AuthPage.LANDING
        }
    }

    when (page) {
        AuthPage.LANDING -> LandingScreen(
            container, signedOutMessage, offline,
            onLogin = { page = AuthPage.LOGIN },
            onRegister = { page = AuthPage.REGISTER },
        )
        AuthPage.LOGIN -> LoginScreen(
            container,
            notice = loginNotice ?: signedOutMessage,
            onBack = { page = AuthPage.LANDING },
            onForgot = { loginNotice = null; page = AuthPage.FORGOT },
            onRegister = { page = AuthPage.REGISTER },
        )
        AuthPage.REGISTER -> RegisterScreen(
            container, form,
            onBack = { page = AuthPage.LANDING },
            onOtpSent = { challenge = it; page = AuthPage.REGISTER_OTP },
            onLogin = { page = AuthPage.LOGIN },
        )
        AuthPage.REGISTER_OTP -> {
            val c = challenge
            if (c != null) {
                RegisterOtpScreen(container, c, onResent = { challenge = it }, onBack = { page = AuthPage.REGISTER })
            } else {
                LaunchedEffect(Unit) { page = AuthPage.REGISTER }
            }
        }
        AuthPage.FORGOT -> ForgotPasswordScreen(
            container,
            onBack = { page = AuthPage.LOGIN },
            onDone = {
                loginNotice = "Kata sandi berhasil diperbarui dan semua sesi lama sudah dikeluarkan. Silakan masuk dengan kata sandi baru."
                page = AuthPage.LOGIN
            },
        )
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
    container: AppContainer,
    notice: String?,
    onBack: () -> Unit,
    onForgot: () -> Unit,
    onRegister: () -> Unit,
) {
    var identitas by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var staffBlocked by remember { mutableStateOf<String?>(null) }
    var lockedUntil by rememberSaveable { mutableLongStateOf(0L) }
    val lockLeft = rememberSecondsUntil(lockedUntil)
    val scope = rememberCoroutineScope()
    val canSubmit = !busy && lockLeft == 0 && identitas.isNotBlank() && password.isNotEmpty()

    fun submit() {
        if (!canSubmit) return
        busy = true
        error = null
        staffBlocked = null
        scope.launch {
            try {
                container.auth.login(identitas, password)
            } catch (e: ApiException) {
                when (e.status) {
                    429 -> lockedUntil = SystemClock.elapsedRealtime() + (e.retryAfterSeconds ?: 900) * 1000L
                    403 -> staffBlocked = e.message
                    else -> error = e.message
                }
            } finally {
                busy = false
            }
        }
    }

    AuthColumn(title = "Masuk", onBack = onBack) {
        notice?.let { Notice(it) }
        OutlinedTextField(
            value = identitas,
            onValueChange = { identitas = it; error = null },
            label = { Text("Email atau nomor HP") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        PasswordField(password, { password = it; error = null }, "Kata sandi", onDone = ::submit)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onForgot) { Text("Lupa kata sandi?") }
        }
        if (lockLeft > 0) {
            Alert(
                "Terlalu banyak percobaan masuk yang gagal. Demi keamanan akun, coba lagi dalam ${formatClock(lockLeft)}.",
            )
        }
        staffBlocked?.let { Alert(it) }
        error?.let { ErrorText(it) }
        Button(onClick = ::submit, enabled = canSubmit, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(
                when {
                    busy -> "Memproses…"
                    lockLeft > 0 -> "Coba lagi dalam ${formatClock(lockLeft)}"
                    else -> "Masuk"
                }
            )
        }
        TextButton(onClick = onRegister, modifier = Modifier.fillMaxWidth()) { Text("Belum punya akun? Daftar") }
    }
}

// -------------------------------------------------------------------- Daftar

/** Isi formulir pendaftaran; bertahan saat kembali dari layar OTP untuk mengubah data. */
private class RegisterForm {
    var nama by mutableStateOf("")
    var email by mutableStateOf("")
    var noHp by mutableStateOf("")
    var tanggalLahir by mutableStateOf<String?>(null)
    var jenisKelamin by mutableStateOf<String?>(null)
    var password by mutableStateOf("")
    var konfirmasi by mutableStateOf("")
    var agreed by mutableStateOf(false)

    companion object {
        val Saver = listSaver<RegisterForm, Any>(
            save = { listOf(it.nama, it.email, it.noHp, it.tanggalLahir ?: "", it.jenisKelamin ?: "", it.agreed) },
            restore = { l ->
                RegisterForm().apply {
                    nama = l[0] as String
                    email = l[1] as String
                    noHp = l[2] as String
                    tanggalLahir = (l[3] as String).ifEmpty { null }
                    jenisKelamin = (l[4] as String).ifEmpty { null }
                    agreed = l[5] as Boolean
                }
            },
        )
    }
}

private val ID_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID"))

/** Pemeriksaan di perangkat dengan aturan yang sama seperti server; server tetap memeriksa ulang. */
private fun RegisterForm.localErrors(): Map<String, String> = buildMap {
    if (nama.trim().length !in 2..100) put("nama", "Nama wajib diisi (2–100 karakter).")
    if (!Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email.trim())) put("email", "Format email tidak valid.")
    val digits = noHp.filter(Char::isDigit)
    if (noHp.isNotBlank() && digits.length !in 9..15) put("noHp", "Nomor HP tidak valid (9–15 digit).")
    if (tanggalLahir == null) put("tanggalLahir", "Pilih tanggal lahir.")
    if (jenisKelamin == null) put("jenisKelamin", "Pilih jenis kelamin.")
    if (!passwordOk(password)) put("password", PASSWORD_RULE)
    else if (konfirmasi != password) put("konfirmasiPassword", "Konfirmasi kata sandi tidak sama.")
    if (!agreed) put("persetujuan", "Centang persetujuan kebijakan privasi dan disclaimer untuk melanjutkan.")
}

@Composable
private fun RegisterScreen(
    container: AppContainer,
    form: RegisterForm,
    onBack: () -> Unit,
    onOtpSent: (OtpChallengeDto) -> Unit,
    onLogin: () -> Unit,
) {
    var fieldErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var showPolicy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun clear(key: String) { if (key in fieldErrors) fieldErrors = fieldErrors - key }

    fun submit() {
        val local = form.localErrors()
        fieldErrors = local
        error = if (local.isNotEmpty()) "Periksa kembali kolom yang ditandai." else null
        if (local.isNotEmpty() || busy) return
        busy = true
        scope.launch {
            try {
                val sent = container.auth.startRegistration(
                    RegisterStartRequest(
                        nama = form.nama.trim(),
                        email = form.email.trim(),
                        noHp = form.noHp.trim().ifEmpty { null },
                        tanggalLahir = form.tanggalLahir!!,
                        jenisKelamin = form.jenisKelamin!!,
                        password = form.password,
                        konfirmasiPassword = form.konfirmasi,
                        setujuKebijakanPrivasi = form.agreed,
                        disclaimerDisetujui = form.agreed,
                    )
                )
                onOtpSent(sent)
            } catch (e: ApiException) {
                fieldErrors = e.fields
                error = e.message
            } finally {
                busy = false
            }
        }
    }

    AuthColumn(title = "Daftar akun pasien", onBack = onBack) {
        Text("Semua kolom wajib diisi, kecuali nomor HP.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        FormField(form.nama, { form.nama = it.take(100); clear("nama") }, "Nama lengkap", fieldErrors["nama"])
        FormField(
            form.email, { form.email = it; clear("email") }, "Email", fieldErrors["email"],
            keyboard = KeyboardType.Email,
            supporting = "Kode verifikasi dikirim ke email ini.",
        )
        FormField(
            form.noHp, { form.noHp = it.filter { c -> c.isDigit() || c in "+ -" }.take(20); clear("noHp") },
            "Nomor HP (opsional)", fieldErrors["noHp"],
            keyboard = KeyboardType.Phone,
            supporting = "Bisa dipakai untuk masuk selain email.",
        )
        BirthDateField(form.tanggalLahir, fieldErrors["tanggalLahir"]) { form.tanggalLahir = it; clear("tanggalLahir") }
        GenderField(form.jenisKelamin, fieldErrors["jenisKelamin"]) { form.jenisKelamin = it; clear("jenisKelamin") }
        PasswordField(
            form.password, { form.password = it; clear("password") }, "Kata sandi",
            supporting = fieldErrors["password"] ?: PASSWORD_RULE,
            isError = "password" in fieldErrors,
        )
        PasswordField(
            form.konfirmasi, { form.konfirmasi = it; clear("konfirmasiPassword") }, "Ulangi kata sandi",
            supporting = fieldErrors["konfirmasiPassword"],
            isError = "konfirmasiPassword" in fieldErrors,
            onDone = ::submit,
        )
        CheckRow(
            checked = form.agreed,
            onChange = { form.agreed = it; clear("persetujuan") },
            title = "Saya menyetujui Kebijakan Privasi dan memahami Screna bukan alat diagnosis",
            desc = "Waktu persetujuan dicatat di akun Anda sesuai UU Pelindungan Data Pribadi.",
        )
        fieldErrors["persetujuan"]?.let { ErrorText(it) }
        TextButton(onClick = { showPolicy = true }) { Text("Baca kebijakan privasi dan disclaimer") }
        error?.let { ErrorText(it) }
        Button(onClick = ::submit, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(if (busy) "Mengirim kode…" else "Daftar")
        }
        TextButton(onClick = onLogin, modifier = Modifier.fillMaxWidth()) { Text("Sudah punya akun? Masuk") }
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
            initialSelectedDateMillis = value?.let { runCatching { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull() },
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
    LaunchedEffect(Unit) { disclaimer = runCatching { container.knowledgeBase.current().disclaimer?.replace("Healio", "Screna") }.getOrNull() }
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
private fun RegisterOtpScreen(
    container: AppContainer,
    challenge: OtpChallengeDto,
    onResent: (OtpChallengeDto) -> Unit,
    onBack: () -> Unit,
) {
    var kode by rememberSaveable(challenge.ref) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun verify() {
        if (busy || kode.length != 6) return
        busy = true
        error = null
        scope.launch {
            try {
                container.auth.verifyRegistration(challenge.ref, kode)
                // Berhasil: status sesi berubah dan aplikasi langsung membuka Beranda.
            } catch (e: ApiException) {
                error = e.message
                kode = ""
            } finally {
                busy = false
            }
        }
    }

    AuthColumn(title = "Verifikasi email", onBack = onBack) {
        Text(
            "Masukkan 6 digit kode yang kami kirim ke ${challenge.dikirimKe}. Kode berlaku 10 menit dan hanya bisa dipakai sekali.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DevCode(challenge.kodeUji)
        OtpField(kode, { kode = it; error = null; if (it.length == 6) verify() }, onDone = ::verify)
        info?.let { Notice(it) }
        error?.let { ErrorText(it) }
        Button(onClick = ::verify, enabled = !busy && kode.length == 6, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(if (busy) "Memeriksa…" else "Verifikasi dan buat akun")
        }
        ResendButton(challenge) {
            scope.launch {
                try {
                    val again = container.auth.resendOtp(challenge.ref)
                    onResent(again)
                    info = "Kode baru dikirim ke ${again.dikirimKe}. Kode sebelumnya tidak berlaku lagi."
                    error = null
                } catch (e: ApiException) {
                    error = e.message
                }
            }
        }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Ubah data pendaftaran") }
    }
}

// -------------------------------------------------------------------- Lupa kata sandi

@Composable
private fun ForgotPasswordScreen(container: AppContainer, onBack: () -> Unit, onDone: () -> Unit) {
    var identitas by rememberSaveable { mutableStateOf("") }
    var challenge by rememberSaveable(stateSaver = ChallengeSaver) { mutableStateOf<OtpChallengeDto?>(null) }
    var kode by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var konfirmasi by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var fieldErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var info by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun send() {
        if (busy || identitas.isBlank()) return
        busy = true
        error = null
        scope.launch {
            try {
                challenge = container.auth.forgotPassword(identitas)
                info = null
            } catch (e: ApiException) {
                error = e.message
            } finally {
                busy = false
            }
        }
    }

    fun reset(c: OtpChallengeDto) {
        val local = buildMap {
            if (!passwordOk(password)) put("passwordBaru", PASSWORD_RULE)
            else if (konfirmasi != password) put("konfirmasiPassword", "Konfirmasi kata sandi tidak sama.")
        }
        fieldErrors = local
        if (busy || kode.length != 6 || local.isNotEmpty()) return
        busy = true
        error = null
        scope.launch {
            try {
                container.auth.resetPassword(c.ref, kode, password, konfirmasi)
                onDone()
            } catch (e: ApiException) {
                fieldErrors = e.fields
                error = e.message
            } finally {
                busy = false
            }
        }
    }

    AuthColumn(title = "Atur ulang kata sandi", onBack = onBack) {
        val c = challenge
        if (c == null) {
            Text(
                "Masukkan email atau nomor HP akun Anda. Kami akan mengirim kode verifikasi ke email akun tersebut.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FormField(identitas, { identitas = it; error = null }, "Email atau nomor HP", null, keyboard = KeyboardType.Email, onDone = ::send)
            error?.let { ErrorText(it) }
            Button(onClick = ::send, enabled = !busy && identitas.isNotBlank(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(if (busy) "Mengirim…" else "Kirim kode")
            }
        } else {
            Text(
                "Jika akun terdaftar, kode 6 digit sudah dikirim ke ${c.dikirimKe}. Kode berlaku 10 menit dan hanya bisa dipakai sekali.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DevCode(c.kodeUji)
            OtpField(kode, { kode = it; error = null })
            PasswordField(
                password, { password = it; fieldErrors = fieldErrors - "passwordBaru" }, "Kata sandi baru",
                supporting = fieldErrors["passwordBaru"] ?: PASSWORD_RULE,
                isError = "passwordBaru" in fieldErrors,
            )
            PasswordField(
                konfirmasi, { konfirmasi = it; fieldErrors = fieldErrors - "konfirmasiPassword" }, "Ulangi kata sandi baru",
                supporting = fieldErrors["konfirmasiPassword"],
                isError = "konfirmasiPassword" in fieldErrors,
                onDone = { reset(c) },
            )
            info?.let { Notice(it) }
            error?.let { ErrorText(it) }
            Button(
                onClick = { reset(c) },
                enabled = !busy && kode.length == 6 && password.isNotEmpty() && konfirmasi.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (busy) "Menyimpan…" else "Simpan kata sandi baru") }
            ResendButton(c) {
                scope.launch {
                    try {
                        val again = container.auth.resendOtp(c.ref)
                        challenge = again
                        kode = ""
                        info = "Kode baru dikirim. Kode sebelumnya tidak berlaku lagi."
                        error = null
                    } catch (e: ApiException) {
                        error = e.message
                    }
                }
            }
            TextButton(onClick = { challenge = null; kode = ""; error = null }, modifier = Modifier.fillMaxWidth()) {
                Text("Ganti email atau nomor HP")
            }
        }
    }
}

// -------------------------------------------------------------------- Persetujuan (akun lama)

/** Ditampilkan setelah masuk bila persetujuan belum tercatat di server dan pencatatan otomatis gagal. */
@Composable
fun ConsentScreen(container: AppContainer, userName: String) {
    var agreed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var disclaimer by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { disclaimer = runCatching { container.knowledgeBase.current().disclaimer?.replace("Healio", "Screna") }.getOrNull() }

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
                        container.auth.acceptDisclaimer()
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

/** Tombol kirim ulang dengan jeda (sesuai [OtpChallengeDto.kirimUlangDetik] dari server). */
@Composable
private fun ResendButton(challenge: OtpChallengeDto, onResend: () -> Unit) {
    var availableAt by rememberSaveable(challenge.ref, challenge.kedaluwarsa) {
        mutableLongStateOf(SystemClock.elapsedRealtime() + challenge.kirimUlangDetik * 1000L)
    }
    val left = rememberSecondsUntil(availableAt)
    TextButton(
        onClick = {
            availableAt = SystemClock.elapsedRealtime() + challenge.kirimUlangDetik * 1000L
            onResend()
        },
        enabled = left == 0,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(if (left > 0) "Kirim ulang kode dalam ${formatClock(left)}" else "Kirim ulang kode") }
}

/** Server pengembangan belum terhubung ke layanan email/SMS, jadi kodenya ikut dikirim untuk pengujian. */
@Composable
private fun DevCode(kode: String?) {
    if (kode == null) return
    Surface(color = HealioTealLight, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("Mode pengembangan", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(
                "Server belum terhubung ke layanan email. Kode Anda: $kode",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Detik tersisa sampai [untilElapsed] (SystemClock.elapsedRealtime), diperbarui tiap detik. */
@Composable
private fun rememberSecondsUntil(untilElapsed: Long): Int {
    fun left() = ((untilElapsed - SystemClock.elapsedRealtime() + 999) / 1000).toInt().coerceAtLeast(0)
    var seconds by remember(untilElapsed) { mutableIntStateOf(left()) }
    LaunchedEffect(untilElapsed) {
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
            color = DangerRed,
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

/** Alamat server hanya diubah sebelum masuk, agar token tidak dipakai ke server lain. */
@Composable
private fun ServerAddress(container: AppContainer) {
    val settings by container.settings.settings.collectAsState(initial = null)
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
