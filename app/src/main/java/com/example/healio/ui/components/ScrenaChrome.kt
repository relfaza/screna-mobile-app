package com.example.healio.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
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

private tailrec fun Context.findActivityForChrome(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForChrome()
    else -> null
}

/**
 * Mengatur warna ikon status bar secara deklaratif (`lightIcons = true` -> ikon putih di atas kanvas gelap/biru).
 * Aman dipakai saat berpindah antar layar tanpa bug warna tersangkut.
 */
@Composable
fun ScrenaStatusBarIcons(lightIcons: Boolean) {
    val view = LocalView.current
    val context = LocalContext.current
    SideEffect {
        val window = context.findActivityForChrome()?.window
        window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !lightIcons }
    }
}

/**
 * Tombol kembali bundar Apple Liquid Glass tanpa mask, tanpa ripple abu-abu, dengan animasi spring lembut.
 */
@Composable
fun ScrenaAdaptiveGlassBackButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.94f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "adaptive_glass_back_scale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(containerColor)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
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
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

/**
 * Halaman standar Screna dengan sticky Apple Liquid Glass header (lapisan blur latar terpisah
 * dari tombol dan judul yang tajam serta simetris, tanpa efek pudar/erode pada tombol kembali).
 */
@Composable
fun ScrenaLiquidGlassPage(
    title: String,
    isScrolled: Boolean,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onColoredCanvas: Color? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (topClearance: Dp) -> Unit,
) {
    val isDark = ScrenaTheme.colors.isDark
    val pageBg = onColoredCanvas ?: MaterialTheme.colorScheme.background
    val useLightHeaderInk = onColoredCanvas != null || isDark

    ScrenaStatusBarIcons(lightIcons = useLightHeaderInk)

    val reducedMotion = rememberReducedMotion()
    val density = LocalDensity.current
    val pageBackdropLayer = rememberGraphicsLayer()
    var contentOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var headerPosInRoot by remember { mutableStateOf(Offset.Zero) }
    val statusTopFallbackPx = with(density) {
        (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 62.dp).roundToPx()
    }
    var headerHeightPx by remember { mutableIntStateOf(statusTopFallbackPx) }
    val headerHeightDp = with(density) { headerHeightPx.toDp() }
    val blurAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "liquid_page_blur_alpha",
    )
    val supportsLiveBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg),
    ) {
        // Konten full-bleed yang mengalir tepat di belakang sticky Liquid Glass header
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords -> contentOriginInRoot = coords.positionInRoot() }
                .drawWithContent {
                    pageBackdropLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(pageBackdropLayer)
                },
        ) {
            content(headerHeightDp)
        }

        // Lapisan kaca buram netral & jernih terpisah dari konten foreground agar tombol selalu tajam
        val headerTintBase = when {
            onColoredCanvas != null -> onColoredCanvas
            isDark -> Color(0xFF151B23)
            else -> Color.White
        }
        val headerTint = headerTintBase.copy(
            alpha = (if (supportsLiveBlur) {
                when {
                    onColoredCanvas != null -> 0.72f
                    isDark -> 0.74f
                    else -> 0.68f
                }
            } else {
                0.94f
            }) * blurAlpha,
        )
        val titleColor = if (onColoredCanvas != null) Color.White else MaterialTheme.colorScheme.onSurface
        val dividerColor = if (onColoredCanvas != null) {
            Color.White.copy(alpha = 0.18f * blurAlpha)
        } else {
            ScrenaTheme.colors.hairline.copy(alpha = blurAlpha)
        }

        val backBg = when {
            onColoredCanvas != null -> Color.White.copy(alpha = 0.16f)
            isDark -> Color(0xFF1E293B).copy(alpha = 0.84f)
            else -> Color.White.copy(alpha = 0.88f)
        }
        val backBorder = when {
            onColoredCanvas != null -> Color.White.copy(alpha = 0.30f)
            else -> ScrenaTheme.colors.hairline
        }
        val backTint = if (onColoredCanvas != null) Color.White else MaterialTheme.colorScheme.onSurface

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onGloballyPositioned { coords -> headerPosInRoot = coords.positionInRoot() }
                .onSizeChanged { size -> headerHeightPx = size.height },
        ) {
            // Layer 1: Background Frosted Blur + Neutral Liquid Glass Wash (terpotong rapi di batas header)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clipToBounds(),
            ) {
                if (supportsLiveBlur && blurAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                alpha = blurAlpha
                                renderEffect = BlurEffect(
                                    radiusX = 36f,
                                    radiusY = 36f,
                                    edgeTreatment = TileMode.Clamp,
                                )
                            }
                            .drawBehind {
                                if (pageBackdropLayer.size.width > 0 && pageBackdropLayer.size.height > 0) {
                                    translate(
                                        left = contentOriginInRoot.x - headerPosInRoot.x,
                                        top = contentOriginInRoot.y - headerPosInRoot.y,
                                    ) {
                                        drawLayer(pageBackdropLayer)
                                    }
                                }
                            },
                    )
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(headerTint),
                )
            }

            // Layer 2: Foreground Tajam & Simetris (40dp kiri, judul tengah, min 40dp kanan)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = 10.dp,
                            bottom = 10.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (onBack != null) {
                            ScrenaAdaptiveGlassBackButton(
                                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = backTint,
                                containerColor = backBg,
                                borderColor = backBorder,
                                onClick = onBack,
                            )
                        }
                    }

                    Text(
                        text = title,
                        style = ScrenaTheme.textScale.subheadline.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp)
                            .semantics { heading() },
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.defaultMinSize(minWidth = 40.dp),
                        content = actions,
                    )
                }
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = dividerColor,
                )
            }
        }
    }
}

/**
 * Overlay status bar blur netral ala Apple Liquid Glass untuk layar root ber-hero (Beranda & Profil)
 * saat sheet konten putih/gelap sudah bergulir melewati batas status bar.
 */
@Composable
fun ScrenaScrollStatusBlurCap(
    backdropLayer: GraphicsLayer,
    backdropOriginInRoot: Offset,
    tintColor: Color = Color.Unspecified,
    isScrolled: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val reducedMotion = rememberReducedMotion()
    val blurAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "scroll_status_blur_alpha",
    )
    if (blurAlpha <= 0.01f) return
    val supportsLiveBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var barPosInRoot by remember { mutableStateOf(Offset.Zero) }

    val baseWash = when {
        tintColor != Color.Unspecified -> tintColor
        isDark -> Color(0xFF121821)
        else -> Color.White
    }
    val washAlpha = if (supportsLiveBlur) {
        if (isDark) 0.72f else 0.62f
    } else {
        0.92f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> barPosInRoot = coords.positionInRoot() }
            .clipToBounds(),
    ) {
        if (supportsLiveBlur) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = blurAlpha
                        renderEffect = BlurEffect(
                            radiusX = 30f,
                            radiusY = 30f,
                            edgeTreatment = TileMode.Clamp,
                        )
                    }
                    .drawBehind {
                        if (backdropLayer.size.width > 0 && backdropLayer.size.height > 0) {
                            translate(
                                left = backdropOriginInRoot.x - barPosInRoot.x,
                                top = backdropOriginInRoot.y - barPosInRoot.y,
                            ) {
                                drawLayer(backdropLayer)
                            }
                        }
                    },
            )
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(baseWash.copy(alpha = washAlpha * blurAlpha))
                    .statusBarsPadding()
                    .height(4.dp),
            )
            HorizontalDivider(
                thickness = 0.5.dp,
                color = ScrenaTheme.colors.hairline.copy(alpha = blurAlpha * 0.75f),
            )
        }
    }
}

/**
 * Lapisan blur kaca buram netral & tipis tepat di area status bar (jam, baterai, notifikasi)
 * untuk halaman tab root berlatar terang/gelap.
 */
@Composable
fun ScrenaTopStatusBlurOverlay(
    backdropLayer: GraphicsLayer?,
    backdropOriginInRoot: Offset,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val supportsLiveBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropLayer != null
    var barPosInRoot by remember { mutableStateOf(Offset.Zero) }
    val washBase = if (isDark) Color(0xFF121821) else Color.White

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> barPosInRoot = coords.positionInRoot() }
            .clipToBounds(),
    ) {
        if (supportsLiveBlur) {
            val layer = backdropLayer
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = BlurEffect(
                            radiusX = 28f,
                            radiusY = 28f,
                            edgeTreatment = TileMode.Clamp,
                        )
                    }
                    .drawBehind {
                        if (layer.size.width > 0 && layer.size.height > 0) {
                            translate(
                                left = backdropOriginInRoot.x - barPosInRoot.x,
                                top = backdropOriginInRoot.y - barPosInRoot.y,
                            ) {
                                drawLayer(layer)
                            }
                        }
                    },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    washBase.copy(
                        alpha = when {
                            supportsLiveBlur && isDark -> 0.56f
                            supportsLiveBlur -> 0.52f
                            else -> 0.85f
                        }
                    )
                )
                .statusBarsPadding()
                .height(2.dp),
        )
    }
}

/**
 * Top bar ringkas untuk halaman detail / wizard / form dengan ruang aman lega dari status bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScrenaTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.90f))
            .statusBarsPadding()
            .padding(top = 6.dp),
    ) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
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
                scrolledContainerColor = Color.Transparent,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
            ),
        )
        HorizontalDivider(thickness = 0.8.dp, color = ScrenaTheme.colors.hairline)
    }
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

    // Lapisan optik Apple Liquid Glass flat (1 warna translucent solid, tanpa gradasi) + border tajam.
    val glassFillColor = if (isDark) {
        Color(0xFF151B23).copy(alpha = if (supportsLiveBlur) 0.78f else 0.94f)
    } else {
        Color.White.copy(alpha = if (supportsLiveBlur) 0.80f else 0.94f)
    }

    val glassHairlineBorder = ext.floatingDockBorder

    val inactiveColor = ext.floatingDockInactiveFg
    val activeAccentColor = if (isDark) Color(0xFF7EC0F2) else Color(0xFF1677C2)
    val activePillTint = if (isDark) Color(0xFF2680C2).copy(alpha = 0.24f) else Color(0xFF1677C2).copy(alpha = 0.14f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDark) 8.dp else 10.dp,
                    shape = capsuleShape,
                    ambientColor = if (isDark) Color.Black.copy(alpha = 0.4f) else Color(0xFF0F172A).copy(alpha = 0.08f),
                    spotColor = if (isDark) Color.Black.copy(alpha = 0.4f) else Color(0xFF0F172A).copy(alpha = 0.10f),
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
                                radiusX = 48f,
                                radiusY = 48f,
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

            // 2. Lapisan kaca translusen solid + border 1dp
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(glassFillColor)
                    .border(width = 1.dp, color = glassHairlineBorder, shape = capsuleShape),
            )

            // 3. Item 5 Tab dengan indikator pill Liquid Glass yang meluncur mulus antar menu
            val activeIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                val tabWidth = maxWidth / tabs.size.coerceAtLeast(1)
                val pillWidth = (tabWidth - 10.dp).coerceAtLeast(40.dp)
                val indicatorOffset by animateDpAsState(
                    targetValue = (tabWidth * activeIndex) + (tabWidth - pillWidth) / 2f,
                    animationSpec = if (reducedMotion) {
                        snap()
                    } else {
                        spring(dampingRatio = 0.80f, stiffness = 420f)
                    },
                    label = "dock_sliding_indicator",
                )

                // Pill kaca aktif tunggal yang bergeser mulus (spring glide)
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset, y = 3.dp)
                        .width(pillWidth)
                        .height(30.dp)
                        .clip(capsuleShape)
                        .background(activePillTint)
                        .border(
                            width = 0.8.dp,
                            color = activeAccentColor.copy(alpha = 0.22f),
                            shape = capsuleShape,
                        ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEach { tab ->
                        val isSelected = currentRoute == tab.route
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val pressScale by animateFloatAsState(
                            targetValue = if (pressed && !reducedMotion) 0.94f else 1f,
                            animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
                            label = "tab_scale_${tab.route}",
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
                                    .height(30.dp)
                                    .padding(horizontal = 10.dp),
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
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            actionColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(horizontal = ScrenaTheme.spacing.md, vertical = ScrenaTheme.spacing.xs)
                .border(
                    width = 1.dp,
                    color = ScrenaTheme.colors.hairline,
                    shape = RoundedCornerShape(ScrenaTheme.radius.card - 2.dp),
                ),
        )
    }
}
