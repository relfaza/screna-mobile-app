package com.example.healio.ui.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.R
import com.example.healio.data.repository.EducationItem
import com.example.healio.data.repository.LastSessionSummary
import com.example.healio.ui.common.FacilityMapsHelper
import com.example.healio.ui.common.FacilitySearchType
import com.example.healio.ui.components.AnimatedEntrance
import com.example.healio.ui.components.ScrenaBadgeTone
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaBottomSheet
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaDestructiveButton
import com.example.healio.ui.components.ScrenaDialog
import com.example.healio.ui.components.ScrenaEmptyState
import com.example.healio.ui.components.ScrenaHeroCard
import com.example.healio.ui.components.ScrenaPillBadge
import com.example.healio.ui.components.ScrenaSecondaryButton
import com.example.healio.ui.components.ScrenaSkeletonCard
import com.example.healio.ui.components.ScrenaTertiaryButton
import com.example.healio.ui.components.triageLabel
import com.example.healio.ui.components.triageRangeBadgeTone
import com.example.healio.ui.components.triageRangeLabel
import com.example.healio.ui.history.formatIso
import com.example.healio.ui.history.triageChipColors
import com.example.healio.ui.theme.ScrenaPalette
import com.example.healio.ui.theme.ScrenaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: HomeViewModel,
    onNavigateToConsent: () -> Unit,
    onNavigateToResumeDraft: (String) -> Unit,
    onNavigateToSessionDetail: (Long) -> Unit,
    onNavigateToEducationDetail: (String) -> Unit,
    onNavigateToNotifications: () -> Unit,
    onOpenFacilities: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                HomeEffect.NavigateToConsent -> onNavigateToConsent()
                is HomeEffect.NavigateToResumeDraft -> onNavigateToResumeDraft(effect.draftId)
                is HomeEffect.NavigateToSessionDetail -> onNavigateToSessionDetail(effect.sessionId)
                is HomeEffect.NavigateToEducationDetail -> onNavigateToEducationDetail(effect.diseaseCode)
                HomeEffect.NavigateToNotifications -> onNavigateToNotifications()
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { vm.onEvent(HomeEvent.Refresh) },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                horizontal = ScrenaTheme.spacing.screenHorizontal,
                vertical = ScrenaTheme.spacing.lg,
            ),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.lg),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header") {
                HomeHeader(
                    firstName = state.firstName,
                    unreadCount = state.snapshot.unreadNotifCount,
                    onClickNotifications = { vm.onEvent(HomeEvent.OpenNotifications) },
                )
            }

            if (state.syncError != null) {
                item(key = "offline_banner") {
                    ScrenaBanner(
                        message = state.syncError!!,
                        tone = ScrenaBannerTone.WARNING,
                        icon = Icons.Outlined.CloudOff,
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = { vm.onEvent(HomeEvent.RetrySync) },
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }

            if (state.snapshot.pendingSyncCount > 0) {
                item(key = "pending_sync") {
                    ScrenaBanner(
                        message = stringResource(R.string.home_pending_sync_banner, state.snapshot.pendingSyncCount),
                        tone = ScrenaBannerTone.INFO,
                        icon = Icons.Outlined.Sync,
                        actionLabel = stringResource(R.string.home_action_sync_short),
                        onAction = { vm.onEvent(HomeEvent.RetrySync) },
                    )
                }
            }

            item(key = "primary_actions") {
                AnimatedEntrance(index = 0) {
                    PrimaryActionSection(
                        hasDraft = state.snapshot.activeDraft != null,
                        onStartScreening = { vm.onEvent(HomeEvent.StartScreeningClick) },
                        onEmergency = { vm.onEvent(HomeEvent.OpenEmergencySheet) },
                        onFindFacilities = onOpenFacilities,
                    )
                }
            }

            item(key = "last_session_section") {
                AnimatedEntrance(index = 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm)) {
                        Text(
                            text = stringResource(R.string.home_section_last_session),
                            style = ScrenaTheme.textScale.title3,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                        when {
                            state.showSkeleton -> ScrenaSkeletonCard()
                            state.snapshot.lastSession != null -> LastSessionCard(
                                session = state.snapshot.lastSession!!,
                                onClick = { vm.onEvent(HomeEvent.OpenLastSession) },
                            )
                            else -> ScrenaEmptyState(
                                title = stringResource(R.string.home_empty_history_title),
                                description = stringResource(R.string.home_empty_history_desc),
                                icon = Icons.Outlined.HealthAndSafety,
                                actionLabel = stringResource(R.string.home_empty_history_cta),
                                onAction = { vm.onEvent(HomeEvent.StartScreeningClick) },
                            )
                        }
                    }
                }
            }

            item(key = "education_section") {
                AnimatedEntrance(index = 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.home_section_education),
                                style = ScrenaTheme.textScale.title3,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.semantics { heading() },
                            )
                            ScrenaPillBadge(
                                text = stringResource(R.string.home_badge_offline_ready),
                                tone = ScrenaBadgeTone.CYAN,
                            )
                        }
                        if (state.showSkeleton && state.snapshot.educationItems.isEmpty()) {
                            ScrenaSkeletonCard()
                        } else {
                            EducationCarousel(
                                items = state.snapshot.educationItems,
                                onOpen = { vm.onEvent(HomeEvent.OpenEducation(it)) },
                            )
                        }
                    }
                }
            }

            item(key = "disclaimer") {
                AnimatedEntrance(index = 3) {
                    ScrenaBanner(
                        message = stringResource(R.string.home_disclaimer_banner),
                        tone = ScrenaBannerTone.WARNING,
                    )
                }
            }
        }
    }

    if (state.showDraftDialog) {
        ScrenaDialog(
            onDismissRequest = { vm.onEvent(HomeEvent.DismissDraftDialog) },
            title = stringResource(R.string.home_draft_dialog_title),
            message = stringResource(R.string.home_draft_dialog_body),
            confirmLabel = stringResource(R.string.home_draft_dialog_resume),
            onConfirm = { vm.onEvent(HomeEvent.ResumeDraft) },
            dismissLabel = stringResource(R.string.home_draft_dialog_new),
            onDismiss = { vm.onEvent(HomeEvent.StartNewDiscardDraft) },
        )
    }

    if (state.showEmergencySheet) {
        EmergencyBottomSheet(
            context = context,
            onDismiss = { vm.onEvent(HomeEvent.DismissEmergencySheet) },
        )
    }
}

@Composable
private fun HomeHeader(
    firstName: String,
    unreadCount: Int,
    onClickNotifications: () -> Unit,
) {
    val notifDesc = if (unreadCount > 0) {
        stringResource(R.string.home_cd_notifications_unread, unreadCount)
    } else {
        stringResource(R.string.home_cd_notifications)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs),
        ) {
            Text(
                text = stringResource(R.string.home_greeting, firstName),
                style = ScrenaTheme.textScale.largeTitle,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.home_subtitle),
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(ScrenaTheme.spacing.sm))
        IconButton(
            onClick = onClickNotifications,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier.size(ScrenaTheme.spacing.minTouchTarget),
        ) {
            BadgedBox(
                badge = {
                    if (unreadCount > 0) {
                        Badge(
                            containerColor = ScrenaTheme.colors.dangerSolid,
                            contentColor = Color.White,
                        ) {
                            Text(
                                text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                style = ScrenaTheme.textScale.caption2,
                            )
                        }
                    }
                },
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = notifDesc,
                    modifier = Modifier.size(ScrenaTheme.iconSize.md),
                )
            }
        }
    }
}

@Composable
private fun PrimaryActionSection(
    hasDraft: Boolean,
    onStartScreening: () -> Unit,
    onEmergency: () -> Unit,
    onFindFacilities: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm)) {
        // Satu elemen hero dengan gradient Deep Medical Cyan halus
        ScrenaHeroCard {
            Surface(
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(ScrenaTheme.radius.pill),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MedicalServices,
                        contentDescription = null,
                        tint = ScrenaTheme.colors.accentGlow,
                        modifier = Modifier.size(ScrenaTheme.iconSize.xs),
                    )
                    Text(
                        text = stringResource(R.string.home_hero_badge),
                        style = ScrenaTheme.textScale.caption1,
                        color = Color.White,
                    )
                }
            }
            Text(
                text = stringResource(R.string.home_hero_title),
                style = ScrenaTheme.textScale.title2,
                color = Color.White,
            )
            Text(
                text = stringResource(if (hasDraft) R.string.home_hero_desc_draft else R.string.home_hero_desc_new),
                style = ScrenaTheme.textScale.footnote,
                color = Color.White.copy(alpha = 0.88f),
            )
            Spacer(Modifier.height(ScrenaTheme.spacing.xxs))
            Button(
                onClick = onStartScreening,
                shape = RoundedCornerShape(ScrenaTheme.radius.button),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = ScrenaPalette.Cyan800,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ScrenaTheme.spacing.buttonHeight),
            ) {
                Text(
                    text = stringResource(if (hasDraft) R.string.home_cta_resume_or_start else R.string.home_cta_start),
                    style = ScrenaTheme.textScale.button,
                )
                Spacer(Modifier.width(ScrenaTheme.spacing.xs))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                )
            }
        }

        // Akses darurat 119 tenang namun selalu menonjol & mudah dijangkau (100% lokal)
        ScrenaCard(
            onClick = onEmergency,
            containerColor = ScrenaTheme.colors.dangerBg,
            shadowElevation = 0.dp,
            contentPadding = ScrenaTheme.spacing.md,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ScrenaTheme.colors.dangerSolid),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Emergency,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(ScrenaTheme.iconSize.md),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_emergency_title),
                        style = ScrenaTheme.textScale.headline,
                        color = ScrenaTheme.colors.dangerFg,
                    )
                    Text(
                        text = stringResource(R.string.home_emergency_subtitle),
                        style = ScrenaTheme.textScale.caption1,
                        color = ScrenaTheme.colors.dangerFg.copy(alpha = 0.85f),
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = ScrenaTheme.colors.dangerFg,
                    modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                )
            }
        }

        // Akses cepat peta faskes terdekat (IGD, Puskesmas, Klinik, RS, Apotek) via Google Maps native
        ScrenaCard(
            onClick = onFindFacilities,
            contentPadding = ScrenaTheme.spacing.md,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ScrenaTheme.colors.cyanTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(ScrenaTheme.iconSize.md),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_faskes_title),
                        style = ScrenaTheme.textScale.headline,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.home_faskes_subtitle),
                        style = ScrenaTheme.textScale.caption1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = ScrenaTheme.colors.textTertiary,
                    modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                )
            }
        }
    }
}

@Composable
private fun LastSessionCard(session: LastSessionSummary, onClick: () -> Unit) {
    val (bg, fg) = triageChipColors(session.triageCode)
    val clickable = session.serverId != null && session.serverId > 0
    val subtitle = when {
        session.isPendingSync -> stringResource(R.string.home_last_session_pending)
        session.isRedFlag -> stringResource(R.string.home_last_session_red_flag)
        else -> stringResource(R.string.home_last_session_complaint, session.complaintCategory)
    }

    ScrenaCard(onClick = if (clickable) onClick else null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScrenaPillBadge(
                text = triageLabel(session.triageCode),
                containerColor = bg,
                contentColor = fg,
            )
            Text(
                text = formatIso(session.createdAtIso),
                style = ScrenaTheme.textScale.caption1,
                color = ScrenaTheme.colors.textTertiary,
            )
        }
        Text(
            text = session.primarySuspectedName ?: session.complaintCategory,
            style = ScrenaTheme.textScale.headline,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = subtitle,
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (clickable) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.home_cd_open_last_session),
                    tint = ScrenaTheme.colors.textTertiary,
                    modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                )
            }
        }
    }
}

@Composable
private fun EducationCarousel(items: List<EducationItem>, onOpen: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm)) {
        items(items, key = { it.diseaseCode }) { item ->
            ScrenaCard(
                onClick = { onOpen(item.diseaseCode) },
                contentPadding = ScrenaTheme.spacing.md,
                modifier = Modifier.width(256.dp),
            ) {
                val isEmergencyRange = triageRangeBadgeTone(item.triageRange) == ScrenaBadgeTone.DANGER
                val rangeBg = if (isEmergencyRange) ScrenaTheme.colors.dangerBg else ScrenaTheme.colors.cyanTint
                val rangeFg = if (isEmergencyRange) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.primary
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(rangeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            tint = rangeFg,
                            modifier = Modifier.size(ScrenaTheme.iconSize.xs),
                        )
                    }
                    Text(
                        text = triageRangeLabel(item.triageRange, fallback = item.diseaseCode),
                        style = ScrenaTheme.textScale.caption1,
                        color = rangeFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = item.title,
                    style = ScrenaTheme.textScale.headline,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.shortDescription,
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_read_guide),
                        style = ScrenaTheme.textScale.caption1,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

/**
 * Bottom Sheet Darurat 100% lokal (tidak memerlukan internet):
 * - Panggil 119 (ACTION_DIAL, tanpa izin CALL_PHONE).
 * - Cari IGD Terdekat (meminta izin ACCESS_COARSE_LOCATION; tetap membuka Maps bila izin ditolak).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmergencyBottomSheet(
    context: Context,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        FacilityMapsHelper.openNearby(context, FacilitySearchType.ER)
        onDismiss()
    }

    ScrenaBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = ScrenaTheme.colors.dangerFg,
                modifier = Modifier.size(ScrenaTheme.iconSize.lg),
            )
            Text(
                text = stringResource(R.string.home_emergency_sheet_title),
                style = ScrenaTheme.textScale.title3,
                color = ScrenaTheme.colors.dangerFg,
            )
        }
        ScrenaBanner(
            message = stringResource(R.string.home_emergency_sheet_warning),
            tone = ScrenaBannerTone.DANGER,
        )
        Spacer(Modifier.height(ScrenaTheme.spacing.xxs))
        ScrenaDestructiveButton(
            text = stringResource(R.string.home_emergency_call_119),
            solid = true,
            leadingIcon = Icons.Outlined.Call,
            onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:119")))
                }
                onDismiss()
            },
        )
        ScrenaSecondaryButton(
            text = stringResource(R.string.home_emergency_find_er),
            leadingIcon = Icons.Outlined.LocalHospital,
            onClick = { locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
        )
        ScrenaTertiaryButton(
            text = stringResource(R.string.cd_close),
            onClick = onDismiss,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
