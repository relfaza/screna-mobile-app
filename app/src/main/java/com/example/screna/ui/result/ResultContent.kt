package com.example.screna.ui.result

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.screna.R
import com.example.screna.domain.engine.ClinicalSupplement
import com.example.screna.domain.engine.ScreeningPathwayCatalog
import com.example.screna.domain.model.Education
import com.example.screna.domain.model.KnowledgeBase
import com.example.screna.domain.model.ScreeningResult
import com.example.screna.domain.model.TriageInfo
import com.example.screna.ui.common.FacilityMapsHelper
import com.example.screna.ui.common.FacilitySearchType
import com.example.screna.ui.components.ScrenaAdaptiveGlassBackButton
import com.example.screna.ui.components.ScrenaBadgeTone
import com.example.screna.ui.components.ScrenaBanner
import com.example.screna.ui.components.ScrenaBannerTone
import com.example.screna.ui.components.ScrenaCard
import com.example.screna.ui.components.ScrenaDestructiveButton
import com.example.screna.ui.components.ScrenaIosSegmentedControl
import com.example.screna.ui.components.ScrenaPillBadge
import com.example.screna.ui.components.ScrenaProgressBar
import com.example.screna.ui.components.ScrenaSecondaryButton
import com.example.screna.ui.components.ScrenaSegmentOption
import com.example.screna.ui.components.ScrenaStatusBarIcons
import com.example.screna.ui.components.triageLabel
import com.example.screna.ui.theme.ScrenaTheme
import com.example.screna.ui.theme.rememberReducedMotion
import com.example.screna.ui.theme.triageBadgeColor
import com.example.screna.ui.theme.triageSurfaceColors

private val CLINICAL_CODE_PAREN_REGEX = Regex(
    "\\s*\\(\\s*¬?(?:F0[1-4]|E0[1-9]|E1[0-1]|G[0-2][0-9]|P0[1-5]|R[0-2][0-9][a-d]?|T[1-3])\\s*\\)"
)

/** Membersihkan kode dokumen dalam tanda kurung dari penjelasan basis pengetahuan sebelum tampil ke pasien. */
fun sanitizeClinicalText(raw: String): String =
    raw.replace(CLINICAL_CODE_PAREN_REGEX, "")
        .replace('\u2014', '-')
        .replace('\u2013', '-')
        .replace(Regex("\\s{2,}"), " ")
        .trim()

/** Warna solid hero sesuai tingkat triase (tanpa gradasi). */
@Composable
fun triageHeroColor(triageCode: String): Color {
    val isDark = ScrenaTheme.colors.isDark
    return when (triageCode.trim().uppercase()) {
        "T1" -> if (isDark) Color(0xFF7F1D1D) else Color(0xFFB91C1C)
        "T2" -> if (isDark) Color(0xFF6B3410) else Color(0xFFB45309)
        else -> if (isDark) Color(0xFF122740) else Color(0xFF1677C2)
    }
}

/** Warna teks pada tombol pill putih di atas hero sesuai tingkat triase. */
@Composable
fun triageHeroCtaFg(triageCode: String): Color {
    val isDark = ScrenaTheme.colors.isDark
    return when (triageCode.trim().uppercase()) {
        "T1" -> if (isDark) Color(0xFF7F1D1D) else Color(0xFF991B1B)
        "T2" -> if (isDark) Color(0xFF6B3410) else Color(0xFF92400E)
        else -> if (isDark) Color(0xFF122740) else Color(0xFF0E5085)
    }
}

/**
 * Scaffold bersama untuk Hasil Skrining (S5/S6) dan Detail Riwayat (S7) agar 100% seragam:
 * hero flat solid dengan pill kaca + CTA putih ber-halo Liquid Glass + sheet melengkung 32dp.
 */
@Composable
fun ResultHeroScaffold(
    triageCode: String,
    badgeIcon: ImageVector,
    headline: String,
    timeframe: String?,
    recommendation: String,
    primaryCtaText: String,
    primaryCtaIcon: ImageVector,
    onPrimaryCta: () -> Unit,
    primaryCtaLoading: Boolean = false,
    topBarTitle: String? = null,
    metaCaption: String? = null,
    onBack: (() -> Unit)? = null,
    liveRegionMode: LiveRegionMode = LiveRegionMode.Polite,
    bottomPadding: Dp = 120.dp,
    sheetContent: @Composable ColumnScope.() -> Unit,
) {
    val isDark = ScrenaTheme.colors.isDark
    val heroBg = triageHeroColor(triageCode)
    val ctaFg = triageHeroCtaFg(triageCode)
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val resultBackdropLayer = rememberGraphicsLayer()
    var contentOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var headerPosInRoot by remember { mutableStateOf(Offset.Zero) }
    val statusTopFallbackPx = with(density) {
        (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 60.dp).roundToPx()
    }
    var headerHeightPx by remember { mutableIntStateOf(statusTopFallbackPx) }
    var heroHeightPx by remember { mutableIntStateOf(0) }
    val headerHeightDp = with(density) { headerHeightPx.toDp() }
    val isOverSheet = heroHeightPx > 0 && scroll.value >= (heroHeightPx - headerHeightPx).coerceAtLeast(1)
    val headerBlurAlpha by animateFloatAsState(
        targetValue = if (scroll.value > 4) 1f else 0f,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "result_header_blur_alpha",
    )
    val supportsLiveBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val hasPinnedHeader = onBack != null || !topBarTitle.isNullOrBlank()

    val ctaInteraction = remember { MutableInteractionSource() }
    val ctaPressed by ctaInteraction.collectIsPressedAsState()
    val ctaScale by animateFloatAsState(
        targetValue = if (ctaPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "result_scaffold_cta_scale",
    )

    ScrenaStatusBarIcons(lightIcons = !isOverSheet || isDark)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Konten full-bleed (hero + sheet 32dp) direkam agar meluncur blur di belakang pinned header
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords -> contentOriginInRoot = coords.positionInRoot() }
                .drawWithContent {
                    resultBackdropLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(resultBackdropLayer)
                },
        ) {
            // Latar solid di bagian atas agar overscroll tetap mulus
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(heroBg),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .semantics { liveRegion = liveRegionMode },
            ) {
                // Hero Header Solid + Elemen Liquid Glass
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBg)
                        .onSizeChanged { size -> heroHeightPx = size.height },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (hasPinnedHeader) {
                                    Modifier.padding(top = headerHeightDp + 6.dp)
                                } else {
                                    Modifier.statusBarsPadding().padding(top = 14.dp)
                                }
                            )
                            .padding(
                                start = ScrenaTheme.spacing.screenHorizontal,
                                end = ScrenaTheme.spacing.screenHorizontal,
                                bottom = 26.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ResultHeroGlassPill(
                            text = triageLabel(triageCode),
                            icon = badgeIcon,
                        )
                        ResultHeroGlassPill(text = "Bukan Diagnosis")
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = headline,
                            style = ScrenaTheme.textScale.title1.copy(
                                fontSize = 27.sp,
                                lineHeight = 33.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.6).sp,
                            ),
                            color = Color.White,
                            modifier = Modifier.semantics { heading() },
                        )
                        if (!timeframe.isNullOrBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f)),
                            ) {
                                Text(
                                    text = "Anjuran waktu: ${sanitizeClinicalText(timeframe)}",
                                    style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White.copy(alpha = 0.94f),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }
                        if (!metaCaption.isNullOrBlank()) {
                            Text(
                                text = sanitizeClinicalText(metaCaption),
                                style = ScrenaTheme.textScale.caption2,
                                color = Color.White.copy(alpha = 0.78f),
                            )
                        }
                    }

                    Text(
                        text = sanitizeClinicalText(recommendation),
                        style = ScrenaTheme.textScale.callout.copy(lineHeight = 21.sp),
                        color = Color.White.copy(alpha = 0.90f),
                    )

                    // Kapsul halo Liquid Glass di sekeliling tombol putih utama
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.padding(5.dp)) {
                            Button(
                                onClick = {
                                    if (!primaryCtaLoading) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPrimaryCta()
                                    }
                                },
                                interactionSource = ctaInteraction,
                                shape = CircleShape,
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = ctaFg,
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
                                Icon(imageVector = primaryCtaIcon, contentDescription = null, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = primaryCtaText,
                                    style = ScrenaTheme.textScale.button.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Seamless Curved Sheet (strip warna hero 40dp hanya di belakang sudut atas, 0 garis batas!)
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
                            .padding(
                                start = ScrenaTheme.spacing.screenHorizontal,
                                end = ScrenaTheme.spacing.screenHorizontal,
                                top = 10.dp,
                                bottom = bottomPadding,
                            ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(ScrenaTheme.colors.hairline),
                        )
                        sheetContent()
                    }
                }
            }
        }
        }

        // Sticky Apple Liquid Glass Top Bar (lapisan blur netral terpisah dari tombol & judul tajam)
        if (hasPinnedHeader) {
            val targetHeaderTint = when {
                scroll.value <= 4 -> Color.Transparent
                isOverSheet && isDark -> Color(0xFF151B23).copy(alpha = if (supportsLiveBlur) 0.74f else 0.94f)
                isOverSheet -> Color.White.copy(alpha = if (supportsLiveBlur) 0.70f else 0.94f)
                else -> heroBg.copy(alpha = if (supportsLiveBlur) 0.56f else 0.88f)
            }
            val headerTint by animateColorAsState(
                targetValue = targetHeaderTint,
                animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                label = "result_header_tint",
            )
            val headerInk by animateColorAsState(
                targetValue = if (isOverSheet) MaterialTheme.colorScheme.onSurface else Color.White,
                animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                label = "result_header_ink",
            )
            val backBg by animateColorAsState(
                targetValue = when {
                    !isOverSheet -> Color.White.copy(alpha = 0.16f)
                    isDark -> Color(0xFF1E293B).copy(alpha = 0.84f)
                    else -> Color.White.copy(alpha = 0.88f)
                },
                animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                label = "result_back_bg",
            )
            val backBorder by animateColorAsState(
                targetValue = if (isOverSheet) ScrenaTheme.colors.hairline else Color.White.copy(alpha = 0.30f),
                animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                label = "result_back_border",
            )
            val dividerColor by animateColorAsState(
                targetValue = when {
                    scroll.value <= 4 -> Color.Transparent
                    isOverSheet -> ScrenaTheme.colors.hairline
                    else -> Color.White.copy(alpha = 0.18f)
                },
                animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                label = "result_header_divider",
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onGloballyPositioned { coords -> headerPosInRoot = coords.positionInRoot() }
                    .onSizeChanged { size -> headerHeightPx = size.height },
            ) {
                // Layer 1: Background Frosted Blur + adaptive glass wash (clipped cleanly at bar bottom)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clipToBounds(),
                ) {
                    if (supportsLiveBlur && headerBlurAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    alpha = headerBlurAlpha
                                    renderEffect = BlurEffect(
                                        radiusX = 36f,
                                        radiusY = 36f,
                                        edgeTreatment = TileMode.Clamp,
                                    )
                                }
                                .drawBehind {
                                    if (resultBackdropLayer.size.width > 0 && resultBackdropLayer.size.height > 0) {
                                        translate(
                                            left = contentOriginInRoot.x - headerPosInRoot.x,
                                            top = contentOriginInRoot.y - headerPosInRoot.y,
                                        ) {
                                            drawLayer(resultBackdropLayer)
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

                // Layer 2: Foreground Tajam & Simetris (40dp kiri, judul tengah, 40dp kanan)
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
                                    contentDescription = "Kembali",
                                    tint = headerInk,
                                    containerColor = backBg,
                                    borderColor = backBorder,
                                    onClick = onBack,
                                )
                            }
                        }
                        if (!topBarTitle.isNullOrBlank()) {
                            Text(
                                text = topBarTitle,
                                style = ScrenaTheme.textScale.subheadline.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.2).sp,
                                ),
                                color = headerInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.size(40.dp))
                    }
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = dividerColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultHeroGlassPill(
    text: String,
    icon: ImageVector? = null,
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.30f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = text,
                style = ScrenaTheme.textScale.caption2.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

/** Label manusiawi untuk kode fakta pada dasar pertimbangan (awalan ¬ = premis negatif). */
fun factLabel(code: String, kb: KnowledgeBase?): String {
    if (code.startsWith("¬")) {
        val base = code.drop(1)
        return when (base) {
            "F02" -> "Bukan kelompok rentan"
            "F03" -> "Tanpa tanda waspada"
            "F04" -> "Tanpa faktor risiko obat"
            "E11" -> "Belum pernah didiagnosis alergi makanan"
            else -> "Tidak: ${factLabel(base, kb)}"
        }
    }
    return when (code) {
        "F01" -> "Durasi gejala"
        "F02" -> "Kelompok rentan"
        "F03" -> "Tanda waspada"
        "F04" -> "Faktor risiko obat pereda nyeri"
        "G21" -> ClinicalSupplement.G21_CARDIAC.label
        "G22" -> ClinicalSupplement.G22_OBSTETRIC.label
        "G23" -> ClinicalSupplement.G23_ANAPHYLAXIS.label
        "NO_DIAGNOSIS" -> "Tidak ada dugaan spesifik"
        "NO_RED_FLAG" -> "Tidak ada tanda bahaya"
        else -> ScreeningPathwayCatalog.ALL_TRIGGER_OPTIONS[code]?.title
            ?: kb?.symptoms?.firstOrNull { it.code == code }?.label
            ?: kb?.diseases?.firstOrNull { it.code == code }?.name
            ?: kb?.triageLevels?.firstOrNull { it.code == code }?.name
            ?: code
    }
}

@Composable
fun SectionCard(title: String, content: @Composable () -> Unit) {
    ScrenaCard(contentPadding = 18.dp) {
        Text(
            text = title,
            style = ScrenaTheme.textScale.headline.copy(fontSize = 16.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        content()
    }
}

@Composable
fun Chip(
    text: String,
    container: Color = ScrenaTheme.colors.surfaceSubtle,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    ScrenaPillBadge(
        text = text,
        containerColor = container,
        contentColor = color,
    )
}

/**
 * Kartu disclosure terlipat bersih (tanpa kotak abu ripple) untuk detail jawaban & pertimbangan.
 */
@Composable
fun ResultDisclosureRowCard(
    title: String,
    badge: String? = null,
    icon: ImageVector? = null,
    defaultExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by rememberSaveable(title) { mutableStateOf(defaultExpanded) }
    val interactionSource = remember { MutableInteractionSource() }

    ScrenaCard(contentPadding = 16.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = null,
                ) { expanded = !expanded }
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = title,
                    style = ScrenaTheme.textScale.headline.copy(fontSize = 15.5.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!badge.isNullOrBlank()) {
                    ScrenaPillBadge(text = badge, tone = ScrenaBadgeTone.NEUTRAL)
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (expanded) "Tutup" else "Lihat rincian",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }
    }
}

/**
 * Baris kondisi dugaan yang rapi dan seragam antara S5, S6, dan S7.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultConditionItem(
    name: String,
    matchPercent: Int,
    description: String,
    matchedSymptoms: List<String> = emptyList(),
    isDanger: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = name,
                style = ScrenaTheme.textScale.headline.copy(fontSize = 15.5.sp),
                color = if (isDanger) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            ScrenaPillBadge(
                text = "$matchPercent% cocok",
                tone = if (isDanger) ScrenaBadgeTone.DANGER else ScrenaBadgeTone.CYAN,
            )
        }
        ScrenaProgressBar(
            progress = (matchPercent / 100f).coerceIn(0f, 1f),
            color = if (isDanger) ScrenaTheme.colors.dangerSolid else MaterialTheme.colorScheme.primary,
        )
        Text(
            text = sanitizeClinicalText(description),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (matchedSymptoms.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                matchedSymptoms.forEach { Chip(it) }
            }
        }
    }
}

/** Baris poin dengan titik indikator warna bersih agar tidak terlihat seperti teks markdown mentah. */
@Composable
fun GuidanceDotRow(
    text: String,
    dotColor: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = sanitizeClinicalText(text),
            style = ScrenaTheme.textScale.callout,
            color = textColor,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Tab Edukasi Non-Farmakologis bersama (Lakukan - Hindari - Ke Dokter) bergaya segmented pill ala Apple.
 */
@Composable
fun EducationTabsCard(
    education: Education?,
    title: String = stringResource(R.string.result_edu_title),
    triggerTips: List<String> = emptyList(),
) {
    var selectedEduTab by rememberSaveable(title) { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.result_edu_tab_do),
        stringResource(R.string.result_edu_tab_avoid),
        stringResource(R.string.result_edu_tab_doctor),
    )

    SectionCard(title) {
        ScrenaSegmentedTabs(
            tabs = tabs,
            selectedIndex = selectedEduTab,
            onSelect = { selectedEduTab = it },
        )
        if (selectedEduTab == 0 && triggerTips.isNotEmpty()) {
            Surface(
                color = ScrenaTheme.colors.surfaceTinted,
                shape = RoundedCornerShape(ScrenaTheme.radius.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(ScrenaTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                ) {
                    ScrenaPillBadge(
                        text = stringResource(R.string.s6_trigger_edu_badge),
                        tone = ScrenaBadgeTone.CYAN,
                    )
                    triggerTips.forEach { tip ->
                        GuidanceDotRow(text = tip, dotColor = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        val bullets = when (selectedEduTab) {
            0 -> education?.doList ?: listOf(
                stringResource(R.string.result_edu_default_do_1),
                stringResource(R.string.result_edu_default_do_2),
                stringResource(R.string.result_edu_default_do_3),
            )
            1 -> education?.avoidList ?: listOf(
                stringResource(R.string.result_edu_default_avoid_1),
                stringResource(R.string.result_edu_default_avoid_2),
            )
            else -> education?.seeDoctorList ?: listOf(
                stringResource(R.string.result_edu_default_doctor_1),
                stringResource(R.string.result_edu_default_doctor_2),
            )
        }
        val dotColor = when (selectedEduTab) {
            0 -> MaterialTheme.colorScheme.primary
            1 -> ScrenaTheme.colors.warnFg
            else -> ScrenaTheme.colors.dangerSolid
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.padding(top = ScrenaTheme.spacing.xxs),
        ) {
            bullets.forEach { GuidanceDotRow(text = it, dotColor = dotColor) }
        }
    }
}

/** Mendelegasikan tab ke [ScrenaIosSegmentedControl] agar transisi meluncur mulus tanpa ripple abu. */
@Composable
fun ScrenaSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    ScrenaIosSegmentedControl(
        options = tabs.map { ScrenaSegmentOption(label = it) },
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
    )
}

/** Item jejak alasan tunggal untuk panel "Dasar Pertimbangan Skrining" tanpa kode teknis. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuleTraceItem(
    step: Int,
    @Suppress("UNUSED_PARAMETER") code: String,
    @Suppress("UNUSED_PARAMETER") expression: String,
    conclusionLabel: String,
    explanation: String,
    matchedFacts: List<String>,
    kb: KnowledgeBase?,
    cfResult: Double? = null,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(top = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$step. ${sanitizeClinicalText(conclusionLabel)}",
                style = ScrenaTheme.textScale.subheadline.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            cfResult?.let {
                ScrenaPillBadge(
                    text = "${(it * 100).toInt()}%",
                    tone = ScrenaBadgeTone.CYAN,
                )
            }
        }
        if (explanation.isNotBlank()) {
            Text(
                text = sanitizeClinicalText(explanation),
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (matchedFacts.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                matchedFacts.forEach { Chip(factLabel(it, kb)) }
            }
        }
    }
}

/**
 * Konten bagian dalam untuk S7 Detail Riwayat (selaras 1:1 dengan tampilan Hasil Skrining S6/S5).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultContent(result: ScreeningResult, kb: KnowledgeBase?, answers: Map<String, Boolean>? = null) {
    val context = LocalContext.current
    val yesLabel = stringResource(R.string.screening_answer_yes)
    val noLabel = stringResource(R.string.screening_answer_no)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (result.triageCode == "T1") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ScrenaDestructiveButton(
                    text = stringResource(R.string.action_call_119),
                    solid = true,
                    leadingIcon = Icons.Outlined.Call,
                    onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:119"))) } },
                    modifier = Modifier.weight(1f),
                )
                ScrenaSecondaryButton(
                    text = stringResource(R.string.action_find_er),
                    pill = true,
                    leadingIcon = Icons.Outlined.LocalHospital,
                    onClick = { FacilityMapsHelper.openNearby(context, FacilitySearchType.ER) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (result.hasRedFlag) {
            SectionCard(stringResource(R.string.result_red_flag_detected)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    result.triggeredRedFlagSymptoms.forEach {
                        GuidanceDotRow(
                            text = it.label,
                            dotColor = ScrenaTheme.colors.dangerSolid,
                            textColor = ScrenaTheme.colors.dangerFg,
                        )
                    }
                    result.redFlagReasons.forEach {
                        Text(
                            text = sanitizeClinicalText(it.explanation),
                            style = ScrenaTheme.textScale.footnote,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        result.triage.dontList?.takeIf { it.isNotEmpty() }?.let { list ->
            SectionCard(stringResource(R.string.result_dont_title)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    list.forEach {
                        GuidanceDotRow(
                            text = it,
                            dotColor = ScrenaTheme.colors.dangerSolid,
                            textColor = ScrenaTheme.colors.dangerFg,
                        )
                    }
                }
            }
        }

        SectionCard(stringResource(R.string.result_suspected_title)) {
            if (result.suspectedDiseases.isEmpty()) {
                Text(
                    text = stringResource(
                        if (result.hasRedFlag) R.string.result_suspected_empty_rf
                        else R.string.result_suspected_empty_r20
                    ),
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    result.suspectedDiseases.forEachIndexed { i, d ->
                        ResultConditionItem(
                            name = if (i == 0) d.name else "${i + 1}. ${d.name}",
                            matchPercent = d.matchPercentage,
                            description = d.shortDescription,
                            matchedSymptoms = d.matchedSymptoms.map { it.label },
                            isDanger = d.code == "P05",
                        )
                        if (i < result.suspectedDiseases.lastIndex) {
                            HorizontalDivider(thickness = 0.6.dp, color = ScrenaTheme.colors.hairline)
                        }
                    }
                }
            }
        }

        if (result.triageCode != "T1") {
            EducationTabsCard(
                education = result.primarySuspected?.education,
                title = stringResource(R.string.result_edu_title),
            )
        }

        SectionCard(stringResource(R.string.result_context_title)) {
            val c = result.contextSummary
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Chip(
                    if (c.durationDays <= 0) stringResource(R.string.result_context_duration_lt1)
                    else stringResource(R.string.result_context_duration_days, c.durationDays)
                )
                Chip(stringResource(R.string.result_context_vulnerable, if (c.isVulnerable) yesLabel else noLabel))
                Chip(stringResource(R.string.result_context_alarm, if (c.hasAlarmSigns) yesLabel else noLabel))
            }
        }

        answers?.takeIf { it.isNotEmpty() }?.let { a ->
            ResultDisclosureRowCard(
                title = stringResource(R.string.result_answers_title),
                badge = "${a.size}",
            ) {
                a.toSortedMap().forEach { (code, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = factLabel(code, kb),
                            style = ScrenaTheme.textScale.footnote,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (value) yesLabel else noLabel,
                            style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
                            color = if (value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (result.firedRules.isNotEmpty()) {
            ResultDisclosureRowCard(
                title = "Dasar Pertimbangan Skrining",
            ) {
                Text(
                    text = "Urutan berikut menjelaskan faktor yang mengarahkan tingkat penanganan ini.",
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                result.firedRules.forEach { f ->
                    RuleTraceItem(
                        step = f.step,
                        code = f.code,
                        expression = f.expression,
                        conclusionLabel = f.conclusionLabel,
                        explanation = f.explanation,
                        matchedFacts = f.matchedFacts,
                        kb = kb,
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.result_kb_footer),
            style = ScrenaTheme.textScale.caption2,
            color = ScrenaTheme.colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TriageSummaryCard(
    triageCode: String,
    triage: TriageInfo,
    notADiagnosisLabel: String = stringResource(R.string.label_not_diagnosis),
    extraActions: (@Composable () -> Unit)? = null,
) {
    val (tBg, tColor) = triageSurfaceColors(triageCode, triage.colorHex, triage.bgHex)
    val badgeBg = triageBadgeColor(triageCode)

    ScrenaCard(
        containerColor = tBg,
        shadowElevation = 0.dp,
        radius = ScrenaTheme.radius.heroCard,
        contentPadding = ScrenaTheme.spacing.lg,
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
        ) {
            ScrenaPillBadge(text = triageLabel(triageCode), containerColor = badgeBg, contentColor = Color.White)
            ScrenaPillBadge(
                text = notADiagnosisLabel,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(text = triage.name, style = ScrenaTheme.textScale.title1, color = tColor)
        Text(
            text = stringResource(R.string.result_timeframe, triage.timeframe),
            style = ScrenaTheme.textScale.subheadline,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = sanitizeClinicalText(triage.recommendation),
            style = ScrenaTheme.textScale.callout,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
        )
        extraActions?.invoke()
    }
}
