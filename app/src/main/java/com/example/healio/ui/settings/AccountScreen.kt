package com.example.healio.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.AppContainer
import com.example.healio.R
import com.example.healio.data.AuthState
import com.example.healio.data.SyncResult
import com.example.healio.data.ThemeMode
import com.example.healio.domain.isVulnerableByAge
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaDestructiveButton
import com.example.healio.ui.components.ScrenaDialog
import com.example.healio.ui.components.ScrenaFilterChip
import com.example.healio.ui.components.ScrenaGroupedSection
import com.example.healio.ui.components.ScrenaListRow
import com.example.healio.ui.components.ScrenaSecondaryButton
import com.example.healio.ui.components.ScrenaTertiaryButton
import com.example.healio.ui.history.formatIso
import com.example.healio.ui.history.formatTime
import com.example.healio.ui.theme.ScrenaTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PROFILE_DATE_FMT = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID"))

/**
 * Tab Profil & Data Diri bergaya grouped settings minimalis ala iOS.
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
    val notFilled = stringResource(R.string.profile_not_filled)
    val genderText = when (user.jenisKelamin) {
        "L" -> stringResource(R.string.screening_subject_gender_m)
        "P" -> stringResource(R.string.screening_subject_gender_f)
        else -> notFilled
    }
    val initials = user.nama
        .trim()
        .split(Regex("\\s+"))
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "S" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = ScrenaTheme.spacing.screenHorizontal,
                vertical = ScrenaTheme.spacing.lg,
            ),
        verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.lg),
    ) {
        Text(
            text = stringResource(R.string.profile_title),
            style = ScrenaTheme.textScale.largeTitle,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )

        // 1. Kartu Data Diri Pasien
        ScrenaCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(ScrenaTheme.colors.cyanTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initials,
                        style = ScrenaTheme.textScale.title3,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = user.nama, style = ScrenaTheme.textScale.title3)
                    Text(
                        text = user.email,
                        style = ScrenaTheme.textScale.footnote,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.profile_phone_row, user.noHp?.takeIf { it.isNotBlank() } ?: notFilled),
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    R.string.profile_birth_gender_row,
                    formattedBirthDate ?: (user.tahunLahir?.toString() ?: notFilled),
                    genderText,
                ),
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            user.riwayatAlergi?.takeIf { it.isNotBlank() }?.let { allergy ->
                Text(
                    text = stringResource(R.string.profile_allergy_row, allergy),
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (user.kelompokRentanManual || isVulnerableByAge(user.tahunLahir)) {
                ScrenaBanner(
                    message = stringResource(R.string.profile_vulnerable_badge),
                    tone = ScrenaBannerTone.INFO,
                )
            }
            Text(
                text = stringResource(
                    R.string.profile_consent_time,
                    user.disclaimerWaktu?.let { formatIso(it) } ?: stringResource(R.string.profile_consent_in_account),
                ),
                style = ScrenaTheme.textScale.caption1,
                color = ScrenaTheme.colors.textTertiary,
            )
            ScrenaSecondaryButton(
                text = stringResource(R.string.profile_edit_btn),
                leadingIcon = Icons.Outlined.Edit,
                height = ScrenaTheme.spacing.compactButtonHeight,
                onClick = onOpenEditProfile,
            )
        }

        // 2. Pengaturan Aplikasi (Grouped list ala iOS)
        ScrenaGroupedSection(title = stringResource(R.string.profile_sec_app)) {
            ScrenaListRow(
                leadingIcon = Icons.Outlined.Notifications,
                title = stringResource(R.string.profile_menu_notif_title),
                subtitle = stringResource(R.string.profile_menu_notif_sub),
                showDividerBelow = true,
                onClick = onOpenNotificationSettings,
            )
            ScrenaListRow(
                leadingIcon = Icons.Outlined.Lock,
                title = stringResource(R.string.profile_menu_password_title),
                subtitle = stringResource(R.string.profile_menu_password_sub),
                showDividerBelow = true,
                onClick = onOpenChangePassword,
            )
            ScrenaListRow(
                leadingIcon = Icons.Outlined.ContactPhone,
                title = stringResource(R.string.profile_menu_emergency_title),
                subtitle = s.emergencyContactPhone?.let {
                    "${s.emergencyContactName ?: stringResource(R.string.s5_family_default)} · $it"
                } ?: stringResource(R.string.profile_menu_emergency_unset),
                showDividerBelow = true,
                onClick = onOpenEmergencyContact,
            )
            Column(
                modifier = Modifier.padding(horizontal = ScrenaTheme.spacing.md, vertical = ScrenaTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ScrenaTheme.colors.cyanTint),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                        )
                    }
                    Column {
                        Text(text = stringResource(R.string.profile_menu_theme_title), style = ScrenaTheme.textScale.subheadline)
                        Text(
                            text = stringResource(R.string.profile_menu_theme_sub),
                            style = ScrenaTheme.textScale.footnote,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
                    ThemeMode.entries.forEach { mode ->
                        ScrenaFilterChip(
                            label = mode.label,
                            selected = s.themeMode == mode,
                            onClick = { scope.launch { container.settings.setThemeMode(mode) } },
                        )
                    }
                }
            }
        }

        // 3. Privasi & Data UU PDP
        ScrenaGroupedSection(title = stringResource(R.string.profile_sec_privacy)) {
            ScrenaListRow(
                leadingIcon = Icons.Outlined.Share,
                title = stringResource(R.string.profile_menu_shares_title),
                subtitle = stringResource(R.string.profile_menu_shares_sub),
                showDividerBelow = true,
                onClick = onOpenActiveShares,
            )
            ScrenaListRow(
                leadingIcon = Icons.Outlined.Description,
                title = stringResource(R.string.profile_menu_policy_title),
                subtitle = stringResource(R.string.profile_menu_policy_sub),
                showDividerBelow = true,
                onClick = onOpenPolicy,
            )
            ScrenaListRow(
                leadingIcon = Icons.Outlined.DeleteForever,
                title = stringResource(R.string.profile_menu_delete_title),
                subtitle = stringResource(R.string.profile_menu_delete_sub),
                destructive = true,
                onClick = onOpenDeleteAccount,
            )
        }

        // 4. Basis Pengetahuan
        SettingsCard(stringResource(R.string.profile_sec_kb)) {
            Text(
                text = stringResource(R.string.profile_kb_version, kbVersion?.toString() ?: "-"),
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            s.lastSyncAt?.let {
                Text(
                    text = stringResource(R.string.profile_kb_last_sync, formatTime(it), s.lastSyncMessage.orEmpty()),
                    style = ScrenaTheme.textScale.caption1,
                    color = ScrenaTheme.colors.textTertiary,
                )
            }
            ScrenaSecondaryButton(
                text = stringResource(if (syncingKb) R.string.profile_kb_checking else R.string.profile_kb_check_btn),
                loading = syncingKb,
                leadingIcon = Icons.Outlined.Sync,
                height = ScrenaTheme.spacing.compactButtonHeight,
                onClick = {
                    syncingKb = true
                    scope.launch {
                        if (container.syncKnowledgeBase() is SyncResult.Updated) {
                            kbVersion = container.knowledgeBase.current().version
                        }
                        syncingKb = false
                    }
                },
            )
            Text(
                text = stringResource(R.string.auth_server_current, s.serverUrl),
                style = ScrenaTheme.textScale.caption1,
                color = ScrenaTheme.colors.textTertiary,
            )
        }

        if (state.pendingSyncCount > 0) {
            ScrenaBanner(
                message = stringResource(R.string.profile_pending_sync_warn, state.pendingSyncCount),
                tone = ScrenaBannerTone.WARNING,
            )
        }

        ScrenaDestructiveButton(
            text = stringResource(if (state.busy) R.string.history_detail_processing else R.string.profile_logout_btn),
            solid = false,
            loading = state.busy,
            leadingIcon = Icons.AutoMirrored.Outlined.Logout,
            onClick = { vm.onEvent(ProfileEvent.RequestLogout) },
        )
    }

    // Dialog Logout — Cek Pending Sync sesuai diagram
    when (state.logoutDialog) {
        LogoutDialogMode.NONE -> Unit
        LogoutDialogMode.PENDING_SYNC_WARNING -> {
            AlertDialog(
                onDismissRequest = { vm.onEvent(ProfileEvent.DismissLogoutDialog) },
                shape = RoundedCornerShape(ScrenaTheme.radius.dialog),
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text(stringResource(R.string.profile_logout_pending_title), style = ScrenaTheme.textScale.title3) },
                text = {
                    Text(
                        text = stringResource(R.string.profile_logout_pending_body, state.pendingSyncCount),
                        style = ScrenaTheme.textScale.callout,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                confirmButton = {
                    ScrenaTertiaryButton(
                        text = stringResource(R.string.profile_logout_sync_btn),
                        onClick = { vm.onEvent(ProfileEvent.SyncAndLogout) },
                    )
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
                        ScrenaTertiaryButton(
                            text = stringResource(R.string.action_cancel),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { vm.onEvent(ProfileEvent.DismissLogoutDialog) },
                        )
                        ScrenaTertiaryButton(
                            text = stringResource(R.string.profile_logout_force_btn),
                            contentColor = ScrenaTheme.colors.dangerFg,
                            onClick = { vm.onEvent(ProfileEvent.ConfirmLogoutNow) },
                        )
                    }
                },
            )
        }
        LogoutDialogMode.STANDARD_CONFIRM -> {
            ScrenaDialog(
                onDismissRequest = { vm.onEvent(ProfileEvent.DismissLogoutDialog) },
                title = stringResource(R.string.profile_logout_confirm_title),
                message = stringResource(R.string.profile_logout_confirm_body),
                confirmLabel = stringResource(R.string.auth_consent_signout),
                onConfirm = { vm.onEvent(ProfileEvent.ConfirmLogoutNow) },
                dismissLabel = stringResource(R.string.action_cancel),
                onDismiss = { vm.onEvent(ProfileEvent.DismissLogoutDialog) },
                destructiveConfirm = true,
            )
        }
    }
}

@Composable
fun SettingsCard(title: String, content: @Composable () -> Unit) {
    ScrenaCard {
        Text(
            text = title,
            style = ScrenaTheme.textScale.headline,
            color = MaterialTheme.colorScheme.onSurface,
        )
        content()
    }
}
