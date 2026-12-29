package com.example.healio.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.healio.R
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion

/**
 * Ruang aman bawah tambahan untuk daftar yang dapat di-scroll agar item terakhir tetap bisa digulir
 * penuh di atas Floating Liquid Glass Dock sementara konten mengalir mulus di belakangnya saat scroll.
 */
val LocalBottomDockClearance = compositionLocalOf { 0.dp }

/**
 * Top bar gaya Large Title ala Apple yang mengecil halus saat konten digulir.
 * Menyatu dengan background saat di atas, dan beralih ke surface halus dengan hairline tipis saat di-scroll.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScrenaLargeTopBar(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val collapsed = scrollBehavior.state.collapsedFraction > 0.55f
    Column(modifier = modifier.fillMaxWidth()) {
        LargeTopAppBar(
            title = {
                Text(
                    text = title,
                    style = if (collapsed) ScrenaTheme.textScale.headline else ScrenaTheme.textScale.largeTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            },
            navigationIcon = {
                if (onBack != null) {
                    ScrenaIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                    )
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                actionIconContentColor = MaterialTheme.colorScheme.onBackground,
            ),
            scrollBehavior = scrollBehavior,
        )
        if (collapsed) {
            HorizontalDivider(thickness = 0.6.dp, color = ScrenaTheme.colors.hairline)
        }
    }
}

/**
 * Top bar ringkas untuk halaman detail / wizard / form.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScrenaTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = ScrenaTheme.textScale.title3,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
        },
        navigationIcon = {
            if (onBack != null) {
                ScrenaIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                )
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            titleContentColor = MaterialTheme.colorScheme.onBackground,
        ),
        modifier = modifier,
    )
}

data class ScrenaNavTab(
    val route: String,
    val label: String,
    val iconOutlined: ImageVector,
    val iconActive: ImageVector = iconOutlined,
)

/**
 * Apple Liquid Glass Floating Pill Navigation Bar:
 * - Menempel rapi di tepi bawah layar (navigationBarsPadding + bottom 12dp) berbentuk kapsul penuh (CircleShape).
 * - Menampilkan real-time GPU backdrop blur (Android 12+/API 31+) atas konten yang digulir di belakangnya,
 *   dilapisi frosted tint, hairline border 1dp (putih 45% Light / 14% Dark), dan indikator pill biru lembut.
 * - Menyertakan soft bottom fade di celah bawah agar konten tidak pernah mengintip di bawah kapsul.
 */
@Composable
fun ScrenaBottomBar(
    tabs: List<ScrenaNavTab>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
) {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val ext = ScrenaTheme.colors
    val isDark = ext.isDark
    val pageBackground = MaterialTheme.colorScheme.background
    val supportsLiveBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropLayer != null
    val capsuleShape = CircleShape
    var dockPosInRoot by remember { mutableStateOf(Offset.Zero) }

    // Lapisan optik Apple Liquid Glass: permukaan translucent lembut + hairline border 1dp.
    val glassFillBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1C1C1E).copy(alpha = if (supportsLiveBlur) 0.68f else 0.92f),
                Color(0xFF101216).copy(alpha = if (supportsLiveBlur) 0.80f else 0.96f),
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (supportsLiveBlur) 0.72f else 0.92f),
                Color(0xFFF6F9FC).copy(alpha = if (supportsLiveBlur) 0.62f else 0.88f),
            )
        )
    }

    val glassHairlineBorder = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.45f)
    }

    val topSheenBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = if (isDark) 0.12f else 0.42f),
            0.40f to Color.Transparent,
        )
    )

    // Fade halus hanya di bagian bawah dock (setelah navigationBarsPadding) agar transisi celah 12dp
    // ke tepi bawah menyatu bersih dengan latar layar tanpa potongan kartu mengintip di bawah kapsul.
    val bottomEdgeFadeBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color.Transparent,
            0.50f to Color.Transparent,
            0.82f to pageBackground.copy(alpha = 0.78f),
            1.0f to pageBackground,
        )
    )

    val inactiveColor = if (isDark) Color(0xFF98989F) else Color(0xFF64748B)
    val activeAccentColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val activePillTint = if (isDark) Color(0xFF38BDF8).copy(alpha = 0.22f) else Color(0xFF0EA5E9).copy(alpha = 0.16f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .background(bottomEdgeFadeBrush)
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDark) 8.dp else 12.dp,
                    shape = capsuleShape,
                    ambientColor = if (isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF0284C7).copy(alpha = 0.12f),
                    spotColor = if (isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF0F2C52).copy(alpha = 0.14f),
                )
                .clip(capsuleShape)
                .onGloballyPositioned { coords -> dockPosInRoot = coords.positionInRoot() },
        ) {
            // 1. Live GPU Backdrop Blur (API 31+) menangkap konten yang sedang digulir tepat di belakang kapsul
            if (supportsLiveBlur) {
                val layer = backdropLayer
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            renderEffect = BlurEffect(
                                radiusX = 50f,
                                radiusY = 50f,
                                edgeTreatment = TileMode.Clamp,
                            )
                        }
                        .drawBehind {
                            if (layer.size.width > 0 && layer.size.height > 0) {
                                translate(
                                    left = backdropOriginInRoot.x - dockPosInRoot.x,
                                    top = backdropOriginInRoot.y - dockPosInRoot.y,
                                ) {
                                    drawLayer(layer)
                                }
                            }
                        },
                )
            }

            // 2. Lapisan kaca translusen + kilau atas + hairline border 1dp
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(glassFillBrush)
                    .background(topSheenBrush)
                    .border(width = 1.dp, color = glassHairlineBorder, shape = capsuleShape),
            )

            // 3. Item 5 Tab dengan indikator pill biru lembut di balik ikon aktif & scale tekan 0.97
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = currentRoute == tab.route
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
                        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
                        label = "tab_scale_${tab.route}",
                    )
                    val pillAlpha by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0f,
                        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                        label = "tab_pill_alpha_${tab.route}",
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) activeAccentColor else inactiveColor,
                        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                        label = "tab_tint_${tab.route}",
                    )
                    val labelTint by animateColorAsState(
                        targetValue = if (isSelected) activeAccentColor else inactiveColor,
                        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                        label = "tab_label_${tab.route}",
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = ScrenaTheme.spacing.minTouchTarget)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(capsuleShape)
                            .semantics { selected = isSelected }
                            .clickable(
                                role = Role.Tab,
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(tab.route)
                                    }
                                },
                            )
                            .padding(vertical = 3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(capsuleShape)
                                .background(activePillTint.copy(alpha = activePillTint.alpha * pillAlpha))
                                .padding(
                                    horizontal = if (tabs.size >= 5) 14.dp else 16.dp,
                                    vertical = 5.dp,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.iconActive else tab.iconOutlined,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = tab.label,
                            style = ScrenaTheme.textScale.caption2.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = labelTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog seragam Screna dengan sudut 24dp, jarak lega, dan dukungan aksi normal / destruktif.
 */
@Composable
fun ScrenaDialog(
    onDismissRequest: () -> Unit,
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String? = null,
    onDismiss: (() -> Unit)? = null,
    destructiveConfirm: Boolean = false,
    confirmEnabled: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(ScrenaTheme.radius.dialog),
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(text = title, style = ScrenaTheme.textScale.title3)
        },
        text = {
            Text(text = message, style = ScrenaTheme.textScale.callout)
        },
        confirmButton = {
            ScrenaTertiaryButton(
                text = confirmLabel,
                onClick = onConfirm,
                enabled = confirmEnabled,
                contentColor = if (destructiveConfirm) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.primary,
            )
        },
        dismissButton = if (!dismissLabel.isNullOrBlank()) {
            {
                ScrenaTertiaryButton(
                    text = dismissLabel,
                    onClick = onDismiss ?: onDismissRequest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            null
        },
    )
}

/**
 * Bottom sheet seragam Screna dengan radius atas 26dp, handle ramping, dan padding insets otomatis.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScrenaBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = ScrenaTheme.radius.sheet, topEnd = ScrenaTheme.radius.sheet),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = ScrenaTheme.spacing.sm, bottom = ScrenaTheme.spacing.xs)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(ScrenaTheme.radius.pill))
                    .background(ScrenaTheme.colors.hairline),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = ScrenaTheme.spacing.lg)
                .padding(bottom = ScrenaTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            content = content,
        )
    }
}

/**
 * SnackbarHost kustom bergaya floating pill lembut dengan kontras tinggi di Light & Dark mode.
 */
@Composable
fun ScrenaSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(ScrenaTheme.radius.card - 2.dp),
            containerColor = MaterialTheme.colorScheme.onSurface,
            contentColor = MaterialTheme.colorScheme.surface,
            actionColor = ScrenaTheme.colors.accentBright,
            modifier = Modifier.padding(horizontal = ScrenaTheme.spacing.md, vertical = ScrenaTheme.spacing.xs),
        )
    }
}
