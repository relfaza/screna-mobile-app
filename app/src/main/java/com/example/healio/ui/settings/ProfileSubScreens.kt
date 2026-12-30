package com.example.healio.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.AppContainer
import com.example.healio.R
import com.example.healio.data.AuthState
import com.example.healio.data.ProfilePhotoStorage
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaCheckRow
import com.example.healio.ui.components.ScrenaDestructiveButton
import com.example.healio.ui.components.ScrenaDialog
import com.example.healio.ui.components.ScrenaEmptyState
import com.example.healio.ui.components.ScrenaFilterChip
import com.example.healio.ui.components.ScrenaGroupedSection
import com.example.healio.ui.components.ScrenaLiquidGlassPage
import com.example.healio.ui.components.ScrenaPasswordField
import com.example.healio.ui.components.ScrenaPrimaryButton
import com.example.healio.ui.components.ScrenaSkyBackdrop
import com.example.healio.ui.components.ScrenaSwitchRow
import com.example.healio.ui.components.ScrenaTertiaryButton
import com.example.healio.ui.components.ScrenaTextField
import com.example.healio.ui.components.ScrenaTopBar
import com.example.healio.ui.history.describeSharedData
import com.example.healio.ui.history.formatIso
import com.example.healio.ui.start.FALLBACK_DISCLAIMER
import com.example.healio.ui.theme.ScrenaTheme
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
    val scroll = rememberScrollState()
    ScrenaLiquidGlassPage(
        title = title,
        onBack = onBack,
        isScrolled = scroll.value > 2,
    ) { topClearance ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(scroll)
                .navigationBarsPadding()
                .padding(
                    start = ScrenaTheme.spacing.screenHorizontal,
                    end = ScrenaTheme.spacing.screenHorizontal,
                    top = topClearance + 14.dp,
                    bottom = 36.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
        ) {
            content()
        }
    }
}

/** Form Edit Profil (`profile/edit`): Nama, No. HP, Tanggal Lahir (<= hari ini), Jenis Kelamin, F02. */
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
    var riwayatAlergi by rememberSaveable(user.id) { mutableStateOf(user.riwayatAlergi.orEmpty()) }
    var openPicker by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profileBitmap by remember(user.id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(user.id) {
        profileBitmap = ProfilePhotoStorage.loadBitmap(context, user.id)
    }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = ProfilePhotoStorage.saveFromUri(context, user.id, uri)
                if (saved != null) profileBitmap = saved
            }
        }
    }

    val formattedDate = tanggalLahir?.let { runCatching { LocalDate.parse(it).format(EDIT_DATE_FMT) }.getOrNull() }.orEmpty()
    val pickLabel = stringResource(R.string.auth_birthdate_cd_pick)

    SettingsSubPage(title = stringResource(R.string.edit_profile_title), onBack = onBack) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ProfileLiquidGlassAvatar(
                name = nama.ifBlank { user.nama },
                bitmap = profileBitmap,
                size = 82.dp,
                onSkyHero = false,
                showCameraBadge = true,
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ScrenaTertiaryButton(
                    text = if (profileBitmap != null) "Ganti Foto" else "Tambah Foto Profil",
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                )
                if (profileBitmap != null) {
                    ScrenaTertiaryButton(
                        text = "Hapus Foto",
                        contentColor = ScrenaTheme.colors.dangerFg,
                        onClick = {
                            scope.launch {
                                if (ProfilePhotoStorage.deletePhoto(context, user.id)) {
                                    profileBitmap = null
                                }
                            }
                        },
                    )
                }
            }
        }

        ScrenaCard {
            ScrenaTextField(
                value = nama,
                onValueChange = { nama = it.take(100) },
                label = stringResource(R.string.auth_name_label),
                errorText = state.fieldErrors["nama"],
            )
            ScrenaTextField(
                value = noHp,
                onValueChange = { noHp = it.filter { c -> c.isDigit() || c in "+ -" }.take(20) },
                label = stringResource(R.string.auth_phone_label),
                errorText = state.fieldErrors["noHp"],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            )
            Box {
                ScrenaTextField(
                    value = formattedDate,
                    onValueChange = {},
                    readOnly = true,
                    label = stringResource(R.string.auth_birthdate_label),
                    supportingText = stringResource(R.string.edit_profile_birth_supporting),
                    errorText = state.fieldErrors["tanggalLahir"],
                    trailingContent = {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                        )
                    },
                )
                Box(Modifier.matchParentSize().clickable(role = Role.Button, onClickLabel = pickLabel) { openPicker = true })
            }

            Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
                Text(text = stringResource(R.string.auth_gender_label), style = ScrenaTheme.textScale.subheadline)
                Row(horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
                    ScrenaFilterChip(
                        label = stringResource(R.string.screening_subject_gender_m),
                        selected = jenisKelamin == "L",
                        onClick = { jenisKelamin = "L" },
                    )
                    ScrenaFilterChip(
                        label = stringResource(R.string.screening_subject_gender_f),
                        selected = jenisKelamin == "P",
                        onClick = { jenisKelamin = "P" },
                    )
                }
                state.fieldErrors["jenisKelamin"]?.let {
                    Text(it, style = ScrenaTheme.textScale.caption1, color = ScrenaTheme.colors.dangerFg)
                }
            }
        }

        ScrenaCard(contentPadding = ScrenaTheme.spacing.sm) {
            ScrenaCheckRow(
                checked = vulnerableManual,
                onCheckedChange = { vulnerableManual = it },
                title = stringResource(R.string.edit_profile_f02_title),
                subtitle = stringResource(R.string.edit_profile_f02_desc),
            )
        }

        ScrenaCard {
            ScrenaTextField(
                value = riwayatAlergi,
                onValueChange = { riwayatAlergi = it.take(250) },
                label = stringResource(R.string.edit_profile_allergy_label),
                placeholder = stringResource(R.string.edit_profile_allergy_placeholder),
                supportingText = stringResource(R.string.edit_profile_allergy_supporting),
                singleLine = false,
            )
        }

        state.message?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.SUCCESS) }
        state.error?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.DANGER) }

        ScrenaPrimaryButton(
            text = stringResource(if (state.busy) R.string.auth_saving else R.string.edit_profile_save_btn),
            loading = state.busy,
            onClick = {
                vm.onEvent(
                    ProfileEvent.SubmitEditProfile(
                        nama = nama,
                        noHp = noHp,
                        tanggalLahir = tanggalLahir,
                        jenisKelamin = jenisKelamin,
                        kelompokRentanManual = vulnerableManual,
                        riwayatAlergi = riwayatAlergi,
                    )
                )
            },
        )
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
                ScrenaTertiaryButton(
                    text = stringResource(R.string.auth_birthdate_pick),
                    enabled = pickerState.selectedDateMillis != null,
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            tanggalLahir = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()
                        }
                        openPicker = false
                    },
                )
            },
            dismissButton = {
                ScrenaTertiaryButton(
                    text = stringResource(R.string.action_cancel),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { openPicker = false },
                )
            },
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

    SettingsSubPage(title = stringResource(R.string.notif_settings_title), onBack = onBack) {
        if (!osNotifGranted && Build.VERSION.SDK_INT >= 33) {
            ScrenaBanner(
                message = stringResource(R.string.notif_settings_os_banner),
                tone = ScrenaBannerTone.WARNING,
                actionLabel = stringResource(R.string.s6_notif_allow),
                onAction = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            )
        }
        ScrenaGroupedSection(title = stringResource(R.string.notif_settings_sec)) {
            ScrenaSwitchRow(
                title = stringResource(R.string.notif_settings_followup_title),
                subtitle = stringResource(R.string.notif_settings_followup_desc),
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
        state.message?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.SUCCESS) }
        state.error?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.DANGER) }
    }
}

/** Ubah Kata Sandi (`settings/password`). */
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

    SettingsSubPage(title = stringResource(R.string.change_pw_title), onBack = onBack) {
        Text(
            text = stringResource(R.string.change_pw_intro),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ScrenaCard {
            ScrenaPasswordField(
                value = oldPw,
                onValueChange = { oldPw = it },
                label = stringResource(R.string.change_pw_old_label),
                errorText = state.fieldErrors["passwordLama"],
            )
            ScrenaPasswordField(
                value = newPw,
                onValueChange = { newPw = it },
                label = stringResource(R.string.auth_new_password_label),
                supportingText = stringResource(R.string.change_pw_rule_hint),
                errorText = state.fieldErrors["passwordBaru"],
            )
            ScrenaPasswordField(
                value = confirmPw,
                onValueChange = { confirmPw = it },
                label = stringResource(R.string.auth_confirm_new_password_label),
                errorText = state.fieldErrors["konfirmasiPassword"],
            )
        }

        state.message?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.SUCCESS) }
        state.error?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.DANGER) }

        ScrenaPrimaryButton(
            text = stringResource(if (state.busy) R.string.auth_saving else R.string.change_pw_save_btn),
            loading = state.busy,
            onClick = { vm.onEvent(ProfileEvent.SubmitChangePassword(oldPw, newPw, confirmPw)) },
        )
    }
}

/** Kontak Darurat Keluarga (`settings/emergency_contact`). */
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
    val removedText = stringResource(R.string.emergency_contact_removed)
    val savedText = stringResource(R.string.emergency_contact_saved)

    SettingsSubPage(title = stringResource(R.string.emergency_contact_title), onBack = onBack) {
        Text(
            text = stringResource(R.string.emergency_contact_intro),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ScrenaCard {
            ScrenaTextField(
                value = name,
                onValueChange = { name = it.take(60); savedMsg = null },
                label = stringResource(R.string.s5_quick_contact_name_label),
            )
            ScrenaTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }.take(20); savedMsg = null },
                label = stringResource(R.string.emergency_contact_phone_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            )
        }
        savedMsg?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.SUCCESS) }
        ScrenaPrimaryButton(
            text = stringResource(R.string.emergency_contact_save_btn),
            onClick = {
                scope.launch {
                    container.settings.setEmergencyContact(name, phone)
                    savedMsg = if (phone.isBlank()) removedText else savedText
                }
            },
        )
    }
}

/** Daftar Izin Berbagi Aktif (`privacy/shares`). */
@Composable
fun ActiveSharesScreen(
    vm: ProfileViewModel,
    onBack: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var confirmRevokeAll by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.onEvent(ProfileEvent.LoadActiveShares) }
    DisposableEffect(Unit) { onDispose { vm.onEvent(ProfileEvent.ClearFeedback) } }

    SettingsSubPage(title = stringResource(R.string.active_shares_title), onBack = onBack) {
        Text(
            text = stringResource(R.string.active_shares_intro),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.message?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.SUCCESS) }
        state.error?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.DANGER) }

        if (state.loadingShares) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (state.activeShares.isEmpty()) {
            ScrenaEmptyState(
                title = stringResource(R.string.active_shares_empty_title),
                description = stringResource(R.string.active_shares_empty_desc),
                icon = Icons.Outlined.Share,
            )
        } else {
            state.activeShares.forEach { share ->
                ScrenaCard {
                    Text(
                        text = share.doctorName ?: stringResource(R.string.active_shares_fallback_doctor, share.token),
                        style = ScrenaTheme.textScale.headline,
                    )
                    Text(
                        text = stringResource(R.string.share_card_data_prefix, describeSharedData(share.options)),
                        style = ScrenaTheme.textScale.footnote,
                    )
                    Text(
                        text = stringResource(R.string.active_shares_meta, formatIso(share.expiresAt), share.openCount),
                        style = ScrenaTheme.textScale.caption1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ScrenaDestructiveButton(
                        text = stringResource(R.string.active_shares_revoke_one),
                        solid = false,
                        enabled = !state.busy,
                        height = ScrenaTheme.spacing.compactButtonHeight,
                        onClick = { vm.onEvent(ProfileEvent.RevokeShare(share.id)) },
                    )
                }
            }

            ScrenaDestructiveButton(
                text = stringResource(R.string.active_shares_revoke_all_btn, state.activeShares.size),
                solid = true,
                enabled = !state.busy,
                onClick = { confirmRevokeAll = true },
            )
        }
    }

    if (confirmRevokeAll) {
        ScrenaDialog(
            onDismissRequest = { confirmRevokeAll = false },
            title = stringResource(R.string.active_shares_revoke_all_title),
            message = stringResource(R.string.active_shares_revoke_all_body, state.activeShares.size),
            confirmLabel = stringResource(R.string.active_shares_revoke_all_confirm),
            onConfirm = {
                confirmRevokeAll = false
                vm.onEvent(ProfileEvent.RevokeAllShares)
            },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { confirmRevokeAll = false },
            destructiveConfirm = true,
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
    LaunchedEffect(Unit) {
        disclaimer = runCatching { container.knowledgeBase.current().disclaimer?.replace("Healio", "Screna") }.getOrNull()
    }

    SettingsSubPage(title = stringResource(R.string.policy_title), onBack = onBack) {
        SettingsCard(stringResource(R.string.policy_sec_clinical)) {
            Text(text = disclaimer ?: FALLBACK_DISCLAIMER, style = ScrenaTheme.textScale.callout)
            Text(
                text = stringResource(R.string.policy_clinical_note),
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SettingsCard(stringResource(R.string.policy_sec_pdp)) {
            Text(text = stringResource(R.string.policy_pdp_1), style = ScrenaTheme.textScale.callout)
            Text(text = stringResource(R.string.policy_pdp_2), style = ScrenaTheme.textScale.callout)
            Text(text = stringResource(R.string.policy_pdp_3), style = ScrenaTheme.textScale.callout)
            user?.disclaimerWaktu?.let {
                Text(
                    text = stringResource(R.string.policy_pdp_recorded, formatIso(it)),
                    style = ScrenaTheme.textScale.caption1,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** Hapus Akun Permanen UU PDP (`privacy/delete_account`). */
@Composable
fun DeleteAccountScreen(
    vm: ProfileViewModel,
    onBack: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var password by rememberSaveable { mutableStateOf("") }
    var confirmed by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) { onDispose { vm.onEvent(ProfileEvent.ClearFeedback) } }

    SettingsSubPage(title = stringResource(R.string.delete_acc_title), onBack = onBack) {
        ScrenaBanner(
            title = stringResource(R.string.delete_acc_warn_title),
            message = stringResource(R.string.delete_acc_warn_body),
            tone = ScrenaBannerTone.DANGER,
        )

        ScrenaCard {
            ScrenaPasswordField(
                value = password,
                onValueChange = { password = it },
                label = stringResource(R.string.delete_acc_pw_label),
                errorText = state.fieldErrors["password"],
            )
            ScrenaCheckRow(
                checked = confirmed,
                onCheckedChange = { confirmed = it },
                title = stringResource(R.string.delete_acc_check_title),
                subtitle = stringResource(R.string.delete_acc_check_desc),
            )
            state.fieldErrors["confirm"]?.let {
                Text(it, style = ScrenaTheme.textScale.caption1, color = ScrenaTheme.colors.dangerFg)
            }
        }

        state.error?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.DANGER) }

        ScrenaDestructiveButton(
            text = stringResource(if (state.busy) R.string.delete_acc_busy else R.string.delete_acc_btn),
            solid = true,
            loading = state.busy,
            onClick = { vm.onEvent(ProfileEvent.SubmitDeleteAccount(password, confirmed)) },
        )
    }
}
