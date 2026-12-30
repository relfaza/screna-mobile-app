package com.example.screna.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.screna.AppContainer
import com.example.screna.BuildConfig
import com.example.screna.R
import com.example.screna.data.remote.ApiException
import com.example.screna.ui.components.ScrenaBanner
import com.example.screna.ui.components.ScrenaBannerTone
import com.example.screna.ui.components.ScrenaCard
import com.example.screna.ui.components.ScrenaCheckRow
import com.example.screna.ui.components.ScrenaIosSegmentedControl
import com.example.screna.ui.components.ScrenaLiquidGlassPage
import com.example.screna.ui.components.ScrenaPasswordField
import com.example.screna.ui.components.ScrenaPrimaryButton
import com.example.screna.ui.components.ScrenaSecondaryButton
import com.example.screna.ui.components.ScrenaSegmentOption
import com.example.screna.ui.components.ScrenaStatusBarIcons
import com.example.screna.ui.components.ScrenaTertiaryButton
import com.example.screna.ui.components.ScrenaTextField
import com.example.screna.ui.screening.screeningCanvasColor
import com.example.screna.ui.start.FALLBACK_DISCLAIMER
import com.example.screna.ui.theme.ScrenaTheme
import com.example.screna.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID"))

/**
 * S2 — Halaman masuk/daftar pasien berbasis [AuthViewModel] (MVVM, ARCH-01).
 */
@Composable
fun AuthFlow(container: AppContainer, signedOutMessage: String?, offline: Boolean) {
    val vm: AuthViewModel = viewModel(
        factory = viewModelFactory { initializer { AuthViewModel(container.authGateway) } }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val reducedMotion = rememberReducedMotion()
    val motion = ScrenaTheme.motion

    BackHandler(enabled = state.page != AuthPage.LANDING) {
        vm.onEvent(AuthEvent.Back)
    }

    AnimatedContent(
        targetState = state.page,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(motion.standardTween(true)) togetherWith fadeOut(motion.exitTween(true))
            } else {
                (fadeIn(motion.standardTween(false)) +
                    slideInHorizontally(motion.standardTween(false)) { it / 18 })
                    .togetherWith(fadeOut(motion.fastTween(false)))
            }
        },
        label = "auth_page_transition",
    ) { page ->
        when (page) {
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
}

// -------------------------------------------------------------------- S2 Landing

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LandingScreen(
    container: AppContainer,
    signedOutMessage: String?,
    offline: Boolean,
    onLogin: () -> Unit,
    onRegister: () -> Unit,
) {
    val isDark = ScrenaTheme.colors.isDark
    val heroBg = screeningCanvasColor(isDark)

    ScrenaStatusBarIcons(lightIcons = true)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(heroBg),
    ) {
        val minViewportHeight = maxHeight
        // Backing bawah sewarna sheet agar overscroll bawah tetap mulus tanpa celah hitam
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(minViewportHeight * 0.45f)
                .background(MaterialTheme.colorScheme.background),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minViewportHeight)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Top,
        ) {
            // Hero Biru Langit Solid + Logo Lambung Screna konsentris Circle-in-Circle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroBg)
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(114.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 5.dp,
                            modifier = Modifier.size(90.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(R.drawable.screna_brand_logo),
                                    contentDescription = stringResource(R.string.app_name),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(56.dp),
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.auth_landing_title)
                                .replace('\u2014', '-')
                                .replace('\u2013', '-'),
                            style = ScrenaTheme.textScale.largeTitle.copy(
                                fontSize = 29.sp,
                                lineHeight = 35.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.7).sp,
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = stringResource(R.string.auth_landing_subtitle)
                                .replace('\u2014', '-')
                                .replace('\u2013', '-'),
                            style = ScrenaTheme.textScale.callout.copy(lineHeight = 22.sp),
                            color = Color.White.copy(alpha = 0.86f),
                            textAlign = TextAlign.Center,
                        )
                    }

                    // 3 Pill Sorotan Apple Liquid Glass
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    ) {
                        LandingHighlightPill(Icons.Outlined.Timer, "Skrining 1 Menit")
                        LandingHighlightPill(Icons.Outlined.AccessibilityNew, "Peta Tubuh 3D")
                        LandingHighlightPill(Icons.Outlined.Description, "Laporan PDF")
                    }
                }
            }

            // Seamless Curved 32dp Content Sheet (menempel rapat 0px ke hero, tanpa celah hitam & tanpa pesan dokter/admin)
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .background(heroBg),
                )
                Surface(
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = minViewportHeight * 0.45f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 14.dp)
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(ScrenaTheme.colors.hairline),
                        )
                        Spacer(Modifier.height(8.dp))

                        signedOutMessage?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.WARNING) }
                        if (offline) {
                            ScrenaBanner(
                                message = stringResource(R.string.auth_landing_offline),
                                tone = ScrenaBannerTone.WARNING,
                            )
                        }

                        ScrenaPrimaryButton(
                            text = stringResource(R.string.auth_landing_login),
                            pill = true,
                            onClick = onLogin,
                        )
                        ScrenaSecondaryButton(
                            text = stringResource(R.string.auth_landing_register),
                            pill = true,
                            onClick = onRegister,
                        )
                        Text(
                            text = "Alat bantu skrining awal & edukasi, bukan diagnosis medis.",
                            style = ScrenaTheme.textScale.caption2.copy(lineHeight = 16.sp),
                            color = ScrenaTheme.colors.textTertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        if (BuildConfig.DEBUG) {
                            Spacer(Modifier.height(4.dp))
                            ServerAddress(container)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LandingHighlightPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(0.9.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            .padding(horizontal = 11.dp, vertical = 6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = label,
            style = ScrenaTheme.textScale.caption2.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = Color.White,
            maxLines = 1,
        )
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

    AuthColumn(
        title = stringResource(R.string.auth_login_title),
        subtitle = "Masuk untuk melanjutkan riwayat skrining Anda.",
        showBrandEmblem = true,
        onBack = { onEvent(AuthEvent.Back) },
    ) {
        notice?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.WARNING) }

        ScrenaCard {
            ScrenaTextField(
                value = state.loginIdentitas,
                onValueChange = { onEvent(AuthEvent.LoginIdentitasChanged(it)) },
                label = stringResource(R.string.auth_identity_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
            ScrenaPasswordField(
                value = state.loginPassword,
                onValueChange = { onEvent(AuthEvent.LoginPasswordChanged(it)) },
                label = stringResource(R.string.auth_password_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onEvent(AuthEvent.SubmitLogin) }),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ScrenaTertiaryButton(
                    text = stringResource(R.string.auth_forgot_link),
                    onClick = { onEvent(AuthEvent.OpenPage(AuthPage.FORGOT)) },
                )
            }
        }

        if (lockLeft > 0) {
            ScrenaBanner(
                message = stringResource(R.string.auth_lockout_msg, formatClock(lockLeft)),
                tone = ScrenaBannerTone.DANGER,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        state.staffBlockedMessage?.let {
            ScrenaBanner(
                message = it,
                tone = ScrenaBannerTone.DANGER,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        state.error?.let { ErrorText(it) }

        ScrenaPrimaryButton(
            text = when {
                state.busy -> stringResource(R.string.history_detail_processing)
                lockLeft > 0 -> stringResource(R.string.auth_lockout_btn, formatClock(lockLeft))
                else -> stringResource(R.string.auth_landing_login)
            },
            pill = true,
            loading = state.busy,
            enabled = canSubmit,
            onClick = { onEvent(AuthEvent.SubmitLogin) },
        )

        ScrenaTertiaryButton(
            text = stringResource(R.string.auth_no_account_cta),
            onClick = { onEvent(AuthEvent.OpenPage(AuthPage.REGISTER)) },
            modifier = Modifier.fillMaxWidth(),
        )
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

    AuthColumn(
        title = stringResource(R.string.auth_register_title),
        subtitle = stringResource(R.string.auth_register_subtitle),
        showBrandEmblem = true,
        onBack = { onEvent(AuthEvent.Back) },
    ) {

        ScrenaCard {
            ScrenaTextField(
                value = form.nama,
                onValueChange = { v -> onEvent(AuthEvent.UpdateRegisterForm({ it.copy(nama = v.take(100)) }, "nama")) },
                label = stringResource(R.string.auth_name_label),
                errorText = fieldErrors["nama"],
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            ScrenaTextField(
                value = form.email,
                onValueChange = { v -> onEvent(AuthEvent.UpdateRegisterForm({ it.copy(email = v) }, "email")) },
                label = stringResource(R.string.auth_email_label),
                supportingText = stringResource(R.string.auth_email_supporting),
                errorText = fieldErrors["email"],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
            ScrenaTextField(
                value = form.noHp,
                onValueChange = { v ->
                    val clean = v.filter { c -> c.isDigit() || c in "+ -" }.take(20)
                    onEvent(AuthEvent.UpdateRegisterForm({ it.copy(noHp = clean) }, "noHp"))
                },
                label = stringResource(R.string.auth_phone_label),
                supportingText = stringResource(R.string.auth_phone_supporting),
                errorText = fieldErrors["noHp"],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
            )
            BirthDateField(form.tanggalLahir, fieldErrors["tanggalLahir"]) { v ->
                onEvent(AuthEvent.UpdateRegisterForm({ it.copy(tanggalLahir = v) }, "tanggalLahir"))
            }
            GenderField(form.jenisKelamin, fieldErrors["jenisKelamin"]) { v ->
                onEvent(AuthEvent.UpdateRegisterForm({ it.copy(jenisKelamin = v) }, "jenisKelamin"))
            }
            ScrenaPasswordField(
                value = form.password,
                onValueChange = { v -> onEvent(AuthEvent.UpdateRegisterForm({ it.copy(password = v) }, "password")) },
                label = stringResource(R.string.auth_password_label),
                supportingText = AuthViewModel.PASSWORD_RULE_TEXT,
                errorText = fieldErrors["password"],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            )
            ScrenaPasswordField(
                value = form.konfirmasi,
                onValueChange = { v -> onEvent(AuthEvent.UpdateRegisterForm({ it.copy(konfirmasi = v) }, "konfirmasiPassword")) },
                label = stringResource(R.string.auth_confirm_password_label),
                errorText = fieldErrors["konfirmasiPassword"],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onEvent(AuthEvent.SubmitRegisterStart) }),
            )
        }

        ScrenaCard(contentPadding = ScrenaTheme.spacing.sm) {
            ScrenaCheckRow(
                checked = form.agreed,
                onCheckedChange = { v -> onEvent(AuthEvent.UpdateRegisterForm({ it.copy(agreed = v) }, "persetujuan")) },
                title = stringResource(R.string.auth_register_agree_title),
                subtitle = stringResource(R.string.auth_register_agree_desc),
            )
        }

        fieldErrors["persetujuan"]?.let { ErrorText(it) }
        ScrenaTertiaryButton(
            text = stringResource(R.string.auth_read_policy),
            onClick = { showPolicy = true },
        )
        state.error?.let { ErrorText(it) }

        ScrenaPrimaryButton(
            text = stringResource(if (state.busy) R.string.auth_sending_code else R.string.auth_register_submit),
            pill = true,
            loading = state.busy,
            onClick = { onEvent(AuthEvent.SubmitRegisterStart) },
        )

        ScrenaTertiaryButton(
            text = stringResource(R.string.auth_have_account_cta),
            onClick = { onEvent(AuthEvent.OpenPage(AuthPage.LOGIN)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showPolicy) PolicyDialog(container) { showPolicy = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthDateField(value: String?, error: String?, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val label = value?.let { runCatching { LocalDate.parse(it).format(ID_DATE) }.getOrNull() } ?: ""
    val pickLabel = stringResource(R.string.auth_birthdate_cd_pick)

    Box {
        ScrenaTextField(
            value = label,
            onValueChange = {},
            readOnly = true,
            label = stringResource(R.string.auth_birthdate_label),
            supportingText = stringResource(R.string.auth_birthdate_supporting),
            errorText = error,
            trailingContent = {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                )
            },
        )
        Box(
            Modifier.matchParentSize().clickable(
                role = Role.Button,
                onClickLabel = pickLabel,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { open = true }
        )
    }
    if (open) {
        val today = LocalDate.now(ZoneOffset.UTC)
        val pickerState = rememberDatePickerState(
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
                ScrenaTertiaryButton(
                    text = stringResource(R.string.auth_birthdate_pick),
                    enabled = pickerState.selectedDateMillis != null,
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString())
                        }
                        open = false
                    },
                )
            },
            dismissButton = {
                ScrenaTertiaryButton(
                    text = stringResource(R.string.action_cancel),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { open = false },
                )
            },
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun GenderField(value: String?, error: String?, onPick: (String) -> Unit) {
    val maleLabel = stringResource(R.string.screening_subject_gender_m)
    val femaleLabel = stringResource(R.string.screening_subject_gender_f)
    val selectedIdx = when (value) {
        "L" -> 0
        "P" -> 1
        else -> -1
    }
    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
        Text(
            text = stringResource(R.string.auth_gender_label),
            style = ScrenaTheme.textScale.subheadline,
            color = if (error != null) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.onSurface,
        )
        ScrenaIosSegmentedControl(
            options = listOf(
                ScrenaSegmentOption(label = maleLabel),
                ScrenaSegmentOption(label = femaleLabel),
            ),
            selectedIndex = selectedIdx.coerceAtLeast(0),
            onSelect = { idx -> onPick(if (idx == 0) "L" else "P") },
        )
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
        shape = RoundedCornerShape(ScrenaTheme.radius.dialog),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.auth_policy_dialog_title), style = ScrenaTheme.textScale.title3) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            ) {
                Text(stringResource(R.string.auth_policy_sec1_title), style = ScrenaTheme.textScale.subheadline)
                Text(stringResource(R.string.auth_policy_sec1_body), style = ScrenaTheme.textScale.footnote)
                Text(stringResource(R.string.auth_policy_sec2_title), style = ScrenaTheme.textScale.subheadline)
                Text(stringResource(R.string.auth_policy_sec2_body), style = ScrenaTheme.textScale.footnote)
                Text(stringResource(R.string.auth_policy_sec3_title), style = ScrenaTheme.textScale.subheadline)
                Text(stringResource(R.string.auth_policy_sec3_body), style = ScrenaTheme.textScale.footnote)
                Text(stringResource(R.string.auth_policy_sec4_title), style = ScrenaTheme.textScale.subheadline)
                Text(disclaimer ?: FALLBACK_DISCLAIMER, style = ScrenaTheme.textScale.footnote)
            }
        },
        confirmButton = {
            ScrenaTertiaryButton(text = stringResource(R.string.cd_close), onClick = onClose)
        },
    )
}

// -------------------------------------------------------------------- OTP pendaftaran

@Composable
private fun RegisterOtpScreen(state: AuthUiState, onEvent: (AuthEvent) -> Unit) {
    val challenge = state.registerChallenge ?: return
    val resendLeft = rememberSecondsUntilEpoch(state.resendAvailableAtEpochMs)

    AuthColumn(title = stringResource(R.string.auth_otp_title), onBack = { onEvent(AuthEvent.Back) }) {
        Text(
            text = stringResource(R.string.auth_otp_desc, challenge.dikirimKe),
            style = ScrenaTheme.textScale.callout,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DevCode(challenge.kodeUji)
        ScrenaCard {
            OtpField(
                value = state.registerOtpCode,
                onChange = { onEvent(AuthEvent.RegisterOtpChanged(it)) },
                onDone = { onEvent(AuthEvent.SubmitRegisterVerify) },
            )
        }
        state.info?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.INFO) }
        state.error?.let { ErrorText(it) }
        ScrenaPrimaryButton(
            text = stringResource(if (state.busy) R.string.auth_otp_verifying else R.string.auth_otp_verify_btn),
            pill = true,
            loading = state.busy,
            enabled = state.registerOtpCode.length == 6,
            onClick = { onEvent(AuthEvent.SubmitRegisterVerify) },
        )
        ScrenaTertiaryButton(
            text = if (resendLeft > 0) {
                stringResource(R.string.auth_otp_resend_wait, formatClock(resendLeft))
            } else {
                stringResource(R.string.auth_otp_resend_btn)
            },
            enabled = !state.busy && resendLeft == 0,
            onClick = { onEvent(AuthEvent.ResendRegisterOtp) },
            modifier = Modifier.fillMaxWidth(),
        )
        ScrenaTertiaryButton(
            text = stringResource(R.string.auth_otp_edit_data),
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            onClick = { onEvent(AuthEvent.Back) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// -------------------------------------------------------------------- Lupa kata sandi

@Composable
private fun ForgotPasswordScreen(state: AuthUiState, onEvent: (AuthEvent) -> Unit) {
    val challenge = state.forgotChallenge
    val resendLeft = rememberSecondsUntilEpoch(state.resendAvailableAtEpochMs)

    AuthColumn(title = stringResource(R.string.auth_forgot_title), onBack = { onEvent(AuthEvent.Back) }) {
        if (challenge == null) {
            Text(
                text = stringResource(R.string.auth_forgot_desc),
                style = ScrenaTheme.textScale.callout,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ScrenaCard {
                ScrenaTextField(
                    value = state.forgotIdentitas,
                    onValueChange = { onEvent(AuthEvent.ForgotIdentitasChanged(it)) },
                    label = stringResource(R.string.auth_identity_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onEvent(AuthEvent.SubmitForgotSend) }),
                )
            }
            state.error?.let { ErrorText(it) }
            ScrenaPrimaryButton(
                text = stringResource(if (state.busy) R.string.auth_forgot_sending else R.string.auth_forgot_send_btn),
                pill = true,
                loading = state.busy,
                enabled = state.forgotIdentitas.isNotBlank(),
                onClick = { onEvent(AuthEvent.SubmitForgotSend) },
            )
        } else {
            Text(
                text = stringResource(R.string.auth_forgot_sent_desc, challenge.dikirimKe),
                style = ScrenaTheme.textScale.callout,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DevCode(challenge.kodeUji)
            ScrenaCard {
                OtpField(state.forgotOtpCode, { onEvent(AuthEvent.ForgotOtpChanged(it)) })
                ScrenaPasswordField(
                    value = state.forgotNewPassword,
                    onValueChange = { onEvent(AuthEvent.ForgotNewPasswordChanged(it)) },
                    label = stringResource(R.string.auth_new_password_label),
                    supportingText = AuthViewModel.PASSWORD_RULE_TEXT,
                    errorText = state.fieldErrors["passwordBaru"],
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                )
                ScrenaPasswordField(
                    value = state.forgotConfirmPassword,
                    onValueChange = { onEvent(AuthEvent.ForgotConfirmPasswordChanged(it)) },
                    label = stringResource(R.string.auth_confirm_new_password_label),
                    errorText = state.fieldErrors["konfirmasiPassword"],
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onEvent(AuthEvent.SubmitForgotReset) }),
                )
            }
            state.info?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.INFO) }
            state.error?.let { ErrorText(it) }
            ScrenaPrimaryButton(
                text = stringResource(if (state.busy) R.string.auth_saving else R.string.auth_forgot_save_btn),
                pill = true,
                loading = state.busy,
                enabled = state.forgotOtpCode.length == 6 && state.forgotNewPassword.isNotEmpty() && state.forgotConfirmPassword.isNotEmpty(),
                onClick = { onEvent(AuthEvent.SubmitForgotReset) },
            )
            ScrenaTertiaryButton(
                text = if (resendLeft > 0) {
                    stringResource(R.string.auth_otp_resend_wait, formatClock(resendLeft))
                } else {
                    stringResource(R.string.auth_otp_resend_btn)
                },
                enabled = !state.busy && resendLeft == 0,
                onClick = { onEvent(AuthEvent.ResendForgotOtp) },
                modifier = Modifier.fillMaxWidth(),
            )
            ScrenaTertiaryButton(
                text = stringResource(R.string.auth_forgot_change_identity),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = { onEvent(AuthEvent.ResetForgotChallenge) },
                modifier = Modifier.fillMaxWidth(),
            )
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

    AuthColumn(title = stringResource(R.string.home_greeting, userName)) {
        Text(
            text = stringResource(R.string.auth_consent_subtitle),
            style = ScrenaTheme.textScale.callout,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ScrenaCard {
            Text(text = disclaimer ?: FALLBACK_DISCLAIMER, style = ScrenaTheme.textScale.callout)
        }
        ScrenaCard(contentPadding = ScrenaTheme.spacing.sm) {
            ScrenaCheckRow(
                checked = agreed,
                onCheckedChange = { agreed = it },
                title = stringResource(R.string.auth_consent_check_title),
                subtitle = stringResource(R.string.auth_consent_check_desc),
            )
        }
        error?.let { ErrorText(it) }
        ScrenaPrimaryButton(
            text = stringResource(if (busy) R.string.auth_saving else R.string.screening_consent_agree),
            pill = true,
            loading = busy,
            enabled = agreed,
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
        )
        ScrenaTertiaryButton(
            text = stringResource(R.string.auth_consent_signout),
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            onClick = { scope.launch { container.signOut() } },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// -------------------------------------------------------------------- komponen lokal

@Composable
private fun AuthColumn(
    title: String,
    subtitle: String? = null,
    showBrandEmblem: Boolean = false,
    onBack: (() -> Unit)? = null,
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
                .navigationBarsPadding()
                .verticalScroll(scroll)
                .padding(
                    start = ScrenaTheme.spacing.screenHorizontal,
                    end = ScrenaTheme.spacing.screenHorizontal,
                    top = topClearance + 14.dp,
                    bottom = 36.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
        ) {
            if (showBrandEmblem || !subtitle.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (showBrandEmblem) {
                        Surface(
                            shape = RoundedCornerShape(15.dp),
                            color = if (ScrenaTheme.colors.isDark) Color(0xFF1E293B) else Color.White,
                            border = BorderStroke(1.dp, ScrenaTheme.colors.hairline),
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(R.drawable.screna_brand_logo),
                                    contentDescription = stringResource(R.string.app_name),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = ScrenaTheme.textScale.footnote.copy(lineHeight = 19.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun OtpField(value: String, onChange: (String) -> Unit, onDone: (() -> Unit)? = null) {
    ScrenaTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(6)) },
        label = stringResource(R.string.auth_otp_label),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
    )
}

@Composable
private fun DevCode(kode: String?) {
    if (kode == null) return
    ScrenaBanner(
        title = stringResource(R.string.auth_dev_mode_title),
        message = stringResource(R.string.auth_dev_mode_body, kode),
        tone = ScrenaBannerTone.INFO,
    )
}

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
    ScrenaBanner(
        message = message,
        tone = ScrenaBannerTone.DANGER,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun ServerAddress(container: AppContainer) {
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    var open by rememberSaveable { mutableStateOf(false) }
    if (settings == null) return

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(ScrenaTheme.colors.surfaceSubtle)
            .border(0.9.dp, ScrenaTheme.colors.hairline, CircleShape)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { open = !open },
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.DeveloperMode,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = if (open) stringResource(R.string.auth_server_close) else "Pengaturan Server",
            style = ScrenaTheme.textScale.caption2.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (open) {
        ScrenaCard {
            com.example.screna.ui.settings.ServerConnectionPanel(container = container)
        }
    }
}
