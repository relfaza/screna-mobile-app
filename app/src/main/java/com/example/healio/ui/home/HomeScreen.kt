package com.example.healio.ui.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.R
import com.example.healio.data.repository.EducationItem
import com.example.healio.data.repository.LastSessionSummary
import com.example.healio.ui.common.FacilityMapsHelper
import com.example.healio.ui.common.FacilitySearchType
import com.example.healio.ui.components.AnimatedEntrance
import com.example.healio.ui.components.ScrenaAvatarBadge
import com.example.healio.ui.components.ScrenaBadgeTone
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaBottomSheet
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaDestructiveButton
import com.example.healio.ui.components.ScrenaDialog
import com.example.healio.ui.components.ScrenaEmptyState
import com.example.healio.ui.components.ScrenaInfoSubTile
import com.example.healio.ui.components.ScrenaPillBadge
import com.example.healio.ui.components.ScrenaSecondaryButton
import com.example.healio.ui.components.ScrenaSkeletonCard
import com.example.healio.ui.components.ScrenaTertiaryButton
import com.example.healio.ui.components.triageLabel
import com.example.healio.ui.components.triageRangeBadgeTone
import com.example.healio.ui.components.triageRangeLabel
import com.example.healio.ui.history.formatIso
import com.example.healio.ui.history.triageChipColors
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion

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
    onOpenEducationTab: () -> Unit,
    onOpenHistoryTab: () -> Unit,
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
            contentPadding = PaddingValues(bottom = 115.dp),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.lg),
            modifier = Modifier.fillMaxSize(),
        ) {
            // 1. Hero Header Biru Langit ala Apple (#38BDF8 -> #0284C7, sudut bawah 28dp)
            item(key = "sky_hero_header") {
                SkyHeroHeader(
                    firstName = state.firstName,
                    unreadCount = state.snapshot.unreadNotifCount,
                    hasDraft = state.snapshot.activeDraft != null,
                    onClickNotifications = { vm.onEvent(HomeEvent.OpenNotifications) },
                    onClickLocationPill = onOpenFacilities,
                    onStartScreening = { vm.onEvent(HomeEvent.StartScreeningClick) },
                )
            }

            // 2. Compact Inline Status Alert satu baris tipis
            if (state.syncError != null || state.snapshot.pendingSyncCount > 0) {
                item(key = "status_banners") {
                    val isOffline = state.syncError != null
                    val pending = state.snapshot.pendingSyncCount
                    val message = when {
                        isOffline && pending > 0 -> stringResource(R.string.home_offline_compact, pending)
                        isOffline -> stringResource(R.string.home_offline_only_compact)
                        else -> stringResource(R.string.home_pending_sync_banner, pending)
                    }
                    Box(Modifier.padding(horizontal = ScrenaTheme.spacing.screenHorizontal)) {
                        CompactInlineStatusAlert(
                            message = message,
                            isOffline = isOffline,
                            actionLabel = stringResource(if (isOffline) R.string.action_retry else R.string.home_action_sync_short),
                            onAction = { vm.onEvent(HomeEvent.RetrySync) },
                        )
                    }
                }
            }

            // 3. Layanan Cepat bergaya Apple Health (Grid 2x2 tanpa panah diagonal kaku)
            item(key = "bento_quick_access") {
                val lastSession = state.snapshot.lastSession
                val historySub = if (lastSession != null) {
                    triageLabel(lastSession.triageCode)
                } else {
                    stringResource(R.string.home_bento_history_empty)
                }
                AnimatedEntrance(index = 0) {
                    Box(Modifier.padding(horizontal = ScrenaTheme.spacing.screenHorizontal)) {
                        QuickServicesAppleGrid(
                            headerTitle = stringResource(R.string.home_bento_header),
                            headerBadge = stringResource(R.string.home_bento_badge),
                            items = listOf(
                                QuickServiceCardData(
                                    title = stringResource(R.string.home_bento_emergency_title),
                                    subtitle = stringResource(R.string.home_bento_emergency_sub),
                                    icon = Icons.Rounded.Emergency,
                                    isDanger = true,
                                    onClick = { vm.onEvent(HomeEvent.OpenEmergencySheet) },
                                ),
                                QuickServiceCardData(
                                    title = stringResource(R.string.home_bento_faskes_title),
                                    subtitle = stringResource(R.string.home_bento_faskes_sub),
                                    icon = Icons.Rounded.LocationOn,
                                    onClick = onOpenFacilities,
                                ),
                                QuickServiceCardData(
                                    title = stringResource(R.string.home_bento_edu_title),
                                    subtitle = stringResource(R.string.home_bento_edu_sub),
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    onClick = onOpenEducationTab,
                                ),
                                QuickServiceCardData(
                                    title = stringResource(R.string.home_bento_history_title),
                                    subtitle = historySub,
                                    icon = Icons.Rounded.History,
                                    onClick = {
                                        if (lastSession != null && (lastSession.serverId ?: 0L) > 0L) {
                                            vm.onEvent(HomeEvent.OpenLastSession)
                                        } else {
                                            onOpenHistoryTab()
                                        }
                                    },
                                ),
                            ),
                        )
                    }
                }
            }

            // 3. Kartu Skrining Terakhir bergaya Ref 1 (Sub-tile berdampingan)
            item(key = "last_session_section") {
                AnimatedEntrance(index = 1) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                        modifier = Modifier.padding(horizontal = ScrenaTheme.spacing.screenHorizontal),
                    ) {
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

            // 4. Carousel Edukasi Pencernaan
            item(key = "education_section") {
                AnimatedEntrance(index = 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ScrenaTheme.spacing.screenHorizontal),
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
                            Box(Modifier.padding(horizontal = ScrenaTheme.spacing.screenHorizontal)) {
                                ScrenaSkeletonCard()
                            }
                        } else {
                            EducationCarousel(
                                items = state.snapshot.educationItems,
                                onOpen = { vm.onEvent(HomeEvent.OpenEducation(it)) },
                            )
                        }
                    }
                }
            }

            // 5. Disclaimer Medis Ringkas
            item(key = "disclaimer") {
                AnimatedEntrance(index = 3) {
                    Box(Modifier.padding(horizontal = ScrenaTheme.spacing.screenHorizontal)) {
                        ScrenaBanner(
                            message = stringResource(R.string.home_disclaimer_banner),
                            tone = ScrenaBannerTone.WARNING,
                        )
                    }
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

/**
 * Hero Header Biru Langit ala Apple:
 * Gradasi vertikal #38BDF8 ke #0284C7 (Light) / navy gelap harmonis (Dark), sudut bawah 28dp,
 * pill lokasi ringkas (height 28dp, teks 11sp), tipografi SF Pro tegas, dan CTA pill putih murni.
 */
@Composable
private fun SkyHeroHeader(
    firstName: String,
    unreadCount: Int,
    hasDraft: Boolean,
    onClickNotifications: () -> Unit,
    onClickLocationPill: () -> Unit,
    onStartScreening: () -> Unit,
) {
    val isDark = ScrenaTheme.colors.isDark
    val notifDesc = if (unreadCount > 0) {
        stringResource(R.string.home_cd_notifications_unread, unreadCount)
    } else {
        stringResource(R.string.home_cd_notifications)
    }
    val heroGradient = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(Color(0xFF16335B), Color(0xFF0E2240))
        } else {
            listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
        }
    )

    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val ctaInteraction = remember { MutableInteractionSource() }
    val ctaPressed by ctaInteraction.collectIsPressedAsState()
    val ctaScale by animateFloatAsState(
        targetValue = if (ctaPressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "home_cta_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(heroGradient),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    start = ScrenaTheme.spacing.screenHorizontal,
                    end = ScrenaTheme.spacing.screenHorizontal,
                    top = 12.dp,
                    bottom = 22.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Baris atas: Avatar inisial + sapaan di kiri, tombol lonceng kaca transparan di kanan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    ScrenaAvatarBadge(
                        name = firstName,
                        size = 40.dp,
                        onSkyHero = true,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = stringResource(R.string.home_greeting_eyebrow),
                            style = ScrenaTheme.textScale.caption2.copy(fontSize = 11.sp),
                            color = Color.White.copy(alpha = 0.84f),
                        )
                        Text(
                            text = stringResource(R.string.home_greeting, firstName),
                            style = ScrenaTheme.textScale.headline.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                }
                Spacer(Modifier.width(ScrenaTheme.spacing.xs))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f))
                        .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClick = onClickNotifications,
                        ),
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
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Pill lokasi & status offline ringkas (height 28dp, teks 11sp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onClickLocationPill,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.18f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.30f)),
                    modifier = Modifier.height(28.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = stringResource(R.string.home_location_pill),
                            style = ScrenaTheme.textScale.caption2.copy(
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.height(28.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.home_hero_badge),
                            style = ScrenaTheme.textScale.caption2.copy(
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                        )
                    }
                }
            }

            // Judul tegas ala SF Pro + subjudul lega
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_hero_title),
                    style = ScrenaTheme.textScale.title1.copy(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        lineHeight = 32.sp,
                    ),
                    color = Color.White,
                )
                Text(
                    text = stringResource(if (hasDraft) R.string.home_hero_desc_draft else R.string.home_hero_desc_new),
                    style = ScrenaTheme.textScale.footnote.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    ),
                    color = Color.White.copy(alpha = 0.88f),
                )
            }

            Spacer(Modifier.height(2.dp))

            // Tombol utama pill putih bersih (#FFFFFF), tinggi 50dp, teks biru tua (#0369A1), ikon vektor medis + panah kanan halus
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onStartScreening()
                },
                interactionSource = ctaInteraction,
                shape = CircleShape,
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0369A1),
                ),
                contentPadding = PaddingValues(horizontal = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .graphicsLayer {
                        scaleX = ctaScale
                        scaleY = ctaScale
                    },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HealthAndSafety,
                            contentDescription = null,
                            tint = Color(0xFF0369A1),
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(if (hasDraft) R.string.home_cta_resume_or_start else R.string.home_cta_start),
                            style = ScrenaTheme.textScale.button.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.1).sp,
                            ),
                            color = Color(0xFF0369A1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF0369A1),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Compact inline alert satu baris tipis (radius 14dp, padding vertikal 10dp) untuk status offline / sinkronisasi.
 */
@Composable
private fun CompactInlineStatusAlert(
    message: String,
    isOffline: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val isDark = ScrenaTheme.colors.isDark
    val containerColor = when {
        isOffline && isDark -> Color(0xFF2B220B)
        isOffline -> Color(0xFFFFFBEB)
        isDark -> Color(0xFF0D2234)
        else -> Color(0xFFF0F9FF)
    }
    val borderColor = when {
        isOffline && isDark -> Color(0xFF533E10)
        isOffline -> Color(0xFFFDE68A)
        isDark -> Color(0xFF1B3F5E)
        else -> Color(0xFFBAE6FD)
    }
    val contentColor = when {
        isOffline && isDark -> Color(0xFFFCD34D)
        isOffline -> Color(0xFF92400E)
        isDark -> Color(0xFF38BDF8)
        else -> Color(0xFF0369A1)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isOffline) Icons.Outlined.CloudOff else Icons.Outlined.Sync,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = message,
                style = ScrenaTheme.textScale.caption1.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = actionLabel,
                style = ScrenaTheme.textScale.caption1.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = contentColor,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

private data class QuickServiceCardData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val isDanger: Boolean = false,
)

/**
 * Grid 2x2 Layanan Cepat bergaya Apple Health:
 * Kartu putih #FFFFFF (Dark: #1C1C1E), sudut 20dp, hairline border 1dp #E5E5EA (Dark: #2C2C2E),
 * tanpa panah diagonal kaku, ikon bulat bertint lembut di kiri atas, judul tegas, dan keterangan abu bersih.
 */
@Composable
private fun QuickServicesAppleGrid(
    headerTitle: String,
    headerBadge: String,
    items: List<QuickServiceCardData>,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = headerTitle,
                style = ScrenaTheme.textScale.title3.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Surface(
                shape = CircleShape,
                color = if (ScrenaTheme.colors.isDark) Color(0xFF1C1C1E) else Color.White,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (ScrenaTheme.colors.isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA),
                ),
            ) {
                Text(
                    text = headerBadge,
                    style = ScrenaTheme.textScale.caption2.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        val rows = items.chunked(2)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            rows.forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    rowItems.forEach { card ->
                        QuickServiceAppleCard(
                            data = card,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickServiceAppleCard(
    data: QuickServiceCardData,
    modifier: Modifier = Modifier,
) {
    val ext = ScrenaTheme.colors
    val isDark = ext.isDark
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "quick_service_scale",
    )

    val cardBg = if (isDark) Color(0xFF1C1C1E) else Color.White
    val cardBorder = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    val iconContainer = if (data.isDanger) {
        if (isDark) Color(0xFF3B1519) else Color(0xFFFEE2E2)
    } else {
        if (isDark) Color(0xFF0C2D42) else Color(0xFFE0F2FE)
    }
    val iconTint = if (data.isDanger) {
        if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
    } else {
        if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    }
    val titleColor = if (data.isDanger) {
        if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shadowElevation = 0.dp,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    data.onClick()
                },
            ),
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconContainer),
            ) {
                Icon(
                    imageVector = data.icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = data.title,
                    style = ScrenaTheme.textScale.headline.copy(
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = data.subtitle,
                    style = ScrenaTheme.textScale.caption1.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
            Text(
                text = session.primarySuspectedName ?: session.complaintCategory,
                style = ScrenaTheme.textScale.headline,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(ScrenaTheme.spacing.xs))
            ScrenaPillBadge(
                text = triageLabel(session.triageCode),
                containerColor = bg,
                contentColor = fg,
            )
        }

        // Dua sub-tile info sejajar (terinspirasi Ref 1: Amina Rahal)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
        ) {
            ScrenaInfoSubTile(
                icon = Icons.Outlined.CalendarToday,
                label = stringResource(R.string.home_subtile_date),
                value = formatIso(session.createdAtIso),
                modifier = Modifier.weight(1f),
            )
            ScrenaInfoSubTile(
                icon = Icons.Outlined.HealthAndSafety,
                label = stringResource(R.string.home_subtile_complaint),
                value = session.complaintCategory,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = subtitle,
                style = ScrenaTheme.textScale.caption1,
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
    LazyRow(
        contentPadding = PaddingValues(horizontal = ScrenaTheme.spacing.screenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
    ) {
        items(items, key = { it.diseaseCode }) { item ->
            ScrenaCard(
                onClick = { onOpen(item.diseaseCode) },
                contentPadding = ScrenaTheme.spacing.md,
                modifier = Modifier.width(264.dp),
            ) {
                val isEmergencyRange = triageRangeBadgeTone(item.triageRange) == ScrenaBadgeTone.DANGER
                val rangeBg = if (isEmergencyRange) ScrenaTheme.colors.dangerBg else ScrenaTheme.colors.skyTint
                val rangeFg = if (isEmergencyRange) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.primary
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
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
