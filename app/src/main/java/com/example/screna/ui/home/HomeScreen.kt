package com.example.screna.ui.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.screna.R
import com.example.screna.data.repository.EducationItem
import com.example.screna.data.repository.LastSessionSummary
import com.example.screna.ui.common.FacilityMapsHelper
import com.example.screna.ui.common.FacilitySearchType
import com.example.screna.ui.components.AnimatedEntrance
import com.example.screna.ui.components.ScrenaBadgeTone
import com.example.screna.ui.components.ScrenaBanner
import com.example.screna.ui.components.ScrenaBannerTone
import com.example.screna.ui.components.ScrenaBottomSheet
import com.example.screna.ui.components.ScrenaCard
import com.example.screna.ui.components.ScrenaDestructiveButton
import com.example.screna.ui.components.ScrenaDialog
import com.example.screna.ui.components.ScrenaEmptyState
import com.example.screna.ui.components.ScrenaPillBadge
import com.example.screna.ui.components.ScrenaScrollStatusBlurCap
import com.example.screna.ui.components.ScrenaSecondaryButton
import com.example.screna.ui.components.ScrenaSkeletonCard
import com.example.screna.ui.components.ScrenaStatusBarIcons
import com.example.screna.ui.components.ScrenaTertiaryButton
import com.example.screna.ui.components.triageLabel
import com.example.screna.ui.components.triageRangeBadgeTone
import com.example.screna.ui.components.triageRangeLabel
import com.example.screna.ui.history.formatIso
import com.example.screna.ui.history.triageChipColors
import com.example.screna.ui.screening.screeningCanvasColor
import com.example.screna.ui.screening.screeningWhiteButtonFg
import com.example.screna.ui.theme.ScrenaTheme
import com.example.screna.ui.theme.rememberReducedMotion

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
    val isDark = ScrenaTheme.colors.isDark
    val heroBg = screeningCanvasColor(isDark)
    val density = LocalDensity.current
    val statusBarPx = with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().roundToPx() }
    var heroHeightPx by remember { mutableIntStateOf(0) }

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

    val listState = rememberLazyListState()
    val isOverSheet = listState.firstVisibleItemIndex >= 1 ||
        (heroHeightPx > 0 && listState.firstVisibleItemScrollOffset >= (heroHeightPx - statusBarPx).coerceAtLeast(1))
    val homeBackdropLayer = rememberGraphicsLayer()
    var homeOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    ScrenaStatusBarIcons(lightIcons = !isOverSheet || isDark)

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { vm.onEvent(HomeEvent.Refresh) },
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .onGloballyPositioned { coords -> homeOriginInRoot = coords.positionInRoot() }
                .drawWithContent {
                    homeBackdropLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(homeBackdropLayer)
                },
        ) {
            // Latar biru flat di belakang area hero agar overscroll atas menyatu halus ala iOS
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .background(heroBg),
            )

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 126.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
            // 1. Hero Biru Solid Aesthetic dengan Medallion Liquid Glass
            item(key = "sky_hero_header") {
                Box(modifier = Modifier.onSizeChanged { size -> heroHeightPx = size.height }) {
                    SkyHeroHeader(
                        firstName = state.firstName,
                        unreadCount = state.snapshot.unreadNotifCount,
                        hasDraft = state.snapshot.activeDraft != null,
                        lastSession = state.snapshot.lastSession,
                        onClickNotifications = { vm.onEvent(HomeEvent.OpenNotifications) },
                        onClickLocationPill = onOpenFacilities,
                        onStartScreening = { vm.onEvent(HomeEvent.StartScreeningClick) },
                    )
                }
            }

            // 2. Seamless Curved Content Sheet (strip biru 40dp hanya di belakang sudut atas, 0 garis batas!)
            item(key = "content_sheet_body") {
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
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            // Handle grabber ala iOS Sheet
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(ScrenaTheme.colors.hairline),
                            )
                        // Compact single-line status alert
                        if (state.syncError != null || state.snapshot.pendingSyncCount > 0) {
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
                                    actionLabel = stringResource(
                                        if (isOffline) R.string.action_retry else R.string.home_action_sync_short
                                    ),
                                    onAction = { vm.onEvent(HomeEvent.RetrySync) },
                                )
                            }
                        }

                        // Skrining Terakhir bergaya baris Apple Health yang tenang
                        AnimatedEntrance(index = 0) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = ScrenaTheme.spacing.screenHorizontal),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_section_last_session),
                                        style = ScrenaTheme.textScale.title3.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.4).sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.semantics { heading() },
                                    )
                                    if (state.snapshot.lastSession != null) {
                                        Text(
                                            text = "Lihat semua",
                                            style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable(
                                                    role = Role.Button,
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = onOpenHistoryTab,
                                                )
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                when {
                                    state.showSkeleton -> ScrenaSkeletonCard()
                                    state.snapshot.lastSession != null -> LastSessionAppleRowCard(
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

                        // Grid 2x2 Layanan Cepat bergaya Apple Health
                        AnimatedEntrance(index = 1) {
                            val lastSession = state.snapshot.lastSession
                            val historySub = if (lastSession != null) {
                                triageLabel(lastSession.triageCode)
                            } else {
                                stringResource(R.string.home_bento_history_empty)
                            }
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

                        // Carousel Panduan Pencernaan
                        AnimatedEntrance(index = 2) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ScrenaTheme.spacing.screenHorizontal),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_section_education),
                                        style = ScrenaTheme.textScale.title3.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.4).sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.semantics { heading() },
                                    )
                                    Surface(
                                        onClick = onOpenEducationTab,
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, ScrenaTheme.colors.hairline),
                                        shadowElevation = 0.dp,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                                        ) {
                                            Text(
                                                text = "Lihat semua",
                                                style = ScrenaTheme.textScale.caption2.copy(
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Icon(
                                                imageVector = Icons.Outlined.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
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

                        // Catatan batas medis yang tenang & tidak berisik
                        Text(
                            text = stringResource(R.string.home_disclaimer_banner)
                                .replace('\u2014', '-')
                                .replace('\u2013', '-'),
                            style = ScrenaTheme.textScale.caption2.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                            ),
                            color = ScrenaTheme.colors.textTertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp, vertical = 4.dp),
                        )
                        }
                    }
                }
            }
        }
    }
    ScrenaScrollStatusBlurCap(
        backdropLayer = homeBackdropLayer,
        backdropOriginInRoot = homeOriginInRoot,
        tintColor = Color.Unspecified,
        isScrolled = isOverSheet,
        modifier = Modifier.align(Alignment.TopCenter),
    )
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
 * Hero Beranda Apple flat biru langit dengan Liquid Glass Medallion Ring di tengah
 * (mengadopsi estetika layar tengah referensi tanpa gradasi warna).
 */
@Composable
private fun SkyHeroHeader(
    firstName: String,
    unreadCount: Int,
    hasDraft: Boolean,
    lastSession: LastSessionSummary?,
    onClickNotifications: () -> Unit,
    onClickLocationPill: () -> Unit,
    onStartScreening: () -> Unit,
) {
    val isDark = ScrenaTheme.colors.isDark
    val heroBg = screeningCanvasColor(isDark)
    val ctaFg = screeningWhiteButtonFg(isDark)
    val notifDesc = if (unreadCount > 0) {
        stringResource(R.string.home_cd_notifications_unread, unreadCount)
    } else {
        stringResource(R.string.home_cd_notifications)
    }

    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val ctaInteraction = remember { MutableInteractionSource() }
    val ctaPressed by ctaInteraction.collectIsPressedAsState()
    val ctaScale by animateFloatAsState(
        targetValue = if (ctaPressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "home_cta_scale",
    )

    val ringTitle = when {
        hasDraft -> "Draf Aktif"
        lastSession != null -> when (lastSession.triageCode.uppercase()) {
            "T1" -> "Perlu IGD"
            "T2" -> "Konsultasi"
            "T3" -> "Rawat Mandiri"
            else -> triageLabel(lastSession.triageCode)
        }
        else -> "Siap Skrining"
    }
    val ringSubtitle = when {
        hasDraft -> "Lanjutkan skrining yang tertunda"
        lastSession != null -> "Skrining terakhir tercatat"
        else -> "Cepat, sekitar 1 menit"
    }
    val ringArcSweep = when {
        hasDraft -> 195f
        lastSession != null -> 275f
        else -> 135f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(heroBg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    start = ScrenaTheme.spacing.screenHorizontal,
                    end = ScrenaTheme.spacing.screenHorizontal,
                    top = 14.dp,
                    bottom = 26.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Baris atas editorial: Sapaan besar + tombol lonceng kaca transparan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_greeting, firstName),
                        style = ScrenaTheme.textScale.title1.copy(
                            fontSize = 27.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = if (hasDraft) {
                            stringResource(R.string.home_hero_desc_draft)
                        } else {
                            "Pantau gejala pencernaanmu dengan tenang"
                        },
                        style = ScrenaTheme.textScale.footnote.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp,
                        ),
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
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

            // Medallion Liquid Glass tengah dengan 1 lingkaran penuh putih terang & bersih
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(168.dp)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStartScreening()
                        },
                    ),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val outerRadius = (size.minDimension / 2f) - 2.dp.toPx()
                    val strokePx = 2.6.dp.toPx()
                    val innerRadius = outerRadius - 9.dp.toPx()
                    // Halo kaca transparan lembut di luar lingkaran putih utama
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f),
                        radius = outerRadius,
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.28f),
                        radius = outerRadius,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    // Cakram kaca dalam halus
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = innerRadius,
                    )
                    // Lingkaran penuh 360 derajat putih terang/hidup
                    drawCircle(
                        color = Color.White,
                        radius = innerRadius,
                        style = Stroke(width = strokePx),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HealthAndSafety,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                    Text(
                        text = ringTitle,
                        style = ScrenaTheme.textScale.headline.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp,
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                    Text(
                        text = ringSubtitle,
                        style = ScrenaTheme.textScale.caption2.copy(
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                        ),
                        color = Color.White.copy(alpha = 0.86f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            }

            // Tombol utama putih solid dibungkus kapsul halo Liquid Glass
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.padding(5.dp)) {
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
                                contentColor = ctaFg,
                            ),
                            contentPadding = PaddingValues(horizontal = 22.dp),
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
                                Text(
                                    text = stringResource(if (hasDraft) R.string.home_cta_resume_or_start else R.string.home_cta_start),
                                    style = ScrenaTheme.textScale.button.copy(
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.2).sp,
                                    ),
                                    color = ctaFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = ctaFg,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }

                // Pill kaca lokasi faskes terdekat yang tenang
                Surface(
                    onClick = onClickLocationPill,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier.height(32.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.home_location_pill),
                            style = ScrenaTheme.textScale.caption2.copy(
                                fontSize = 11.5.sp,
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
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Kartu Skrining Terakhir bergaya baris Apple Health minimalis (bersih, 1 baris judul + 1 baris meta).
 */
@Composable
private fun LastSessionAppleRowCard(session: LastSessionSummary, onClick: () -> Unit) {
    val (bg, fg) = triageChipColors(session.triageCode)
    val clickable = session.serverId != null && session.serverId > 0
    val dateLabel = formatIso(session.createdAtIso)
    val subtitle = when {
        session.isPendingSync -> "$dateLabel - Menunggu sinkronisasi"
        session.isRedFlag -> "$dateLabel - Tanda bahaya tercatat"
        else -> "$dateLabel - ${session.complaintCategory}"
    }

    ScrenaCard(
        onClick = if (clickable) onClick else null,
        contentPadding = 15.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(bg),
            ) {
                Icon(
                    imageVector = Icons.Rounded.HealthAndSafety,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = session.primarySuspectedName ?: session.complaintCategory,
                        style = ScrenaTheme.textScale.subheadline.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    ScrenaPillBadge(
                        text = triageLabel(session.triageCode),
                        containerColor = bg,
                        contentColor = fg,
                    )
                }
                Text(
                    text = subtitle,
                    style = ScrenaTheme.textScale.caption1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (clickable) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.home_cd_open_last_session),
                    tint = ScrenaTheme.colors.textTertiary,
                    modifier = Modifier.size(18.dp),
                )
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
        shape = RoundedCornerShape(16.dp),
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
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onAction,
                    )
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
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ScrenaTheme.colors.hairline),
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
    val isDark = ScrenaTheme.colors.isDark
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "quick_service_scale",
    )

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
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ScrenaTheme.colors.hairline),
        shadowElevation = 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 130.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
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
private fun EducationCarousel(items: List<EducationItem>, onOpen: (String) -> Unit) {
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 1.35f)
    val cardHeight = (212f * fontScale).dp

    LazyRow(
        contentPadding = PaddingValues(horizontal = ScrenaTheme.spacing.screenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items, key = { it.diseaseCode }) { item ->
            HomeEducationCarouselCard(
                item = item,
                onClick = { onOpen(item.diseaseCode) },
                modifier = Modifier
                    .width(256.dp)
                    .height(cardHeight),
            )
        }
    }
}

@Composable
private fun HomeEducationCarouselCard(
    item: EducationItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "home_edu_card_scale",
    )

    val isEmergencyRange = triageRangeBadgeTone(item.triageRange) == ScrenaBadgeTone.DANGER
    val rangeBg = if (isEmergencyRange) ScrenaTheme.colors.dangerBg else ScrenaTheme.colors.skyTint
    val rangeFg = if (isEmergencyRange) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.primary
    val organRes: Int? = when {
        item.diseaseCode.equals("P01", ignoreCase = true) ||
            item.diseaseCode.equals("P02", ignoreCase = true) -> R.drawable.ic_organ_esophagus_stomach
        item.diseaseCode.equals("P03", ignoreCase = true) -> R.drawable.ic_organ_intestine_diarrhea
        item.diseaseCode.equals("P04", ignoreCase = true) -> R.drawable.ic_organ_colon_constipation
        item.diseaseCode.equals("P05", ignoreCase = true) -> R.drawable.ic_organ_appendix
        else -> null
    }
    val shape = RoundedCornerShape(22.dp)

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ScrenaTheme.colors.hairline),
        shadowElevation = 0.dp,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(rangeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (organRes != null) {
                            Icon(
                                painter = painterResource(organRes),
                                contentDescription = null,
                                tint = rangeFg,
                                modifier = Modifier.size(19.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = null,
                                tint = rangeFg,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    ScrenaPillBadge(
                        text = triageRangeLabel(item.triageRange, fallback = item.diseaseCode),
                        containerColor = rangeBg,
                        contentColor = rangeFg,
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = item.title,
                    style = ScrenaTheme.textScale.headline.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 20.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.25).sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = item.shortDescription,
                    style = ScrenaTheme.textScale.footnote.copy(
                        lineHeight = 18.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 3,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.home_read_guide),
                    style = ScrenaTheme.textScale.caption1.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(ScrenaTheme.colors.skyTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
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
