package com.example.healio.ui.screening

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.healio.ui.components.ScrenaStatusBarIcons
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion

/**
 * Warna kanvas flat biru langit Apple untuk seluruh layar Mulai Skrining.
 * Sengaja menggunakan satu warna solid tanpa gradasi sesuai pedoman desain Screna.
 */
internal fun screeningCanvasColor(isDark: Boolean): Color =
    if (isDark) Color(0xFF122740) else Color(0xFF1677C2)

/**
 * Warna teks dan ikon di atas tombol pill atau lingkaran putih pada kanvas skrining.
 */
internal fun screeningWhiteButtonFg(isDark: Boolean): Color =
    if (isDark) Color(0xFF122740) else Color(0xFF0E5085)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Menjaga ikon status bar (jam, baterai, sinyal) tetap putih tajam saat berada di kanvas biru.
 */
@Composable
internal fun ScreeningLightStatusBarIcons(enabled: Boolean = true) {
    if (enabled) {
        ScrenaStatusBarIcons(lightIcons = true)
    }
}

/**
 * Indikator progres 4 segmen horizontal putih di bagian atas layar skrining.
 */
@Composable
internal fun AestheticSegmentedProgressBar(
    totalSteps: Int = 4,
    activeStep: Int,
    hasRedFlag: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val safeTotal = totalSteps.coerceAtLeast(1)
    val clampedActive = activeStep.coerceIn(1, safeTotal)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(safeTotal) { index ->
            val isCompletedOrCurrent = index < clampedActive
            val isCurrentWithRedFlag = hasRedFlag && index == clampedActive - 1
            val targetColor = when {
                isCurrentWithRedFlag -> Color(0xFFFCA5A5)
                isCompletedOrCurrent -> Color.White
                else -> Color.White.copy(alpha = 0.28f)
            }
            val barColor by animateColorAsState(
                targetValue = targetColor,
                animationSpec = ScrenaTheme.motion.fastTween(rememberReducedMotion()),
                label = "segment_color_$index",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(barColor),
            )
        }
    }
}

/**
 * Judul editorial putih rata tengah dengan opsional badge kaca dan subjudul tenang.
 */
@Composable
internal fun AestheticStepHeading(
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!badge.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.30f)),
            ) {
                Text(
                    text = badge,
                    style = ScrenaTheme.textScale.caption1.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.1.sp,
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
        Text(
            text = title,
            style = ScrenaTheme.textScale.title1.copy(
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = ScrenaTheme.textScale.footnote.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                ),
                color = Color.White.copy(alpha = 0.84f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Tombol pilihan aesthetic bergaya kapsul transparan dengan garis tepi putih putus-putus.
 * Saat dipilih, berubah mulus menjadi kapsul putih solid dengan teks biru tua dan ikon centang.
 */
@Composable
internal fun AestheticDashedPill(
    title: String,
    subtitle: String? = null,
    selected: Boolean = false,
    leadingIcon: ImageVector? = null,
    @DrawableRes leadingDrawableRes: Int? = null,
    compactGrid: Boolean = false,
    uniformCornerRadius: Dp? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "dashed_pill_scale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.11f),
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "dashed_pill_bg",
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) screeningWhiteButtonFg(isDark) else Color.White,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "dashed_pill_fg",
    )
    val subtitleColor by animateColorAsState(
        targetValue = if (selected) {
            screeningWhiteButtonFg(isDark).copy(alpha = 0.78f)
        } else {
            Color.White.copy(alpha = 0.80f)
        },
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "dashed_pill_sub",
    )
    val dashAlpha by animateFloatAsState(
        targetValue = if (selected) 0f else 0.62f,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "dashed_pill_dash_alpha",
    )
    val hasLeading = leadingDrawableRes != null || leadingIcon != null
    val isCompact = subtitle.isNullOrBlank()
    val effectiveRadius = uniformCornerRadius ?: when {
        compactGrid -> 20.dp
        isCompact -> 999.dp
        else -> 24.dp
    }
    val shape = RoundedCornerShape(effectiveRadius)
    val isPillShape = !compactGrid && isCompact && uniformCornerRadius == null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (compactGrid) 68.dp else 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor)
            .drawBehind {
                if (dashAlpha > 0.01f) {
                    val strokePx = 1.25.dp.toPx()
                    val half = strokePx / 2f
                    val radiusPx = if (isPillShape) size.height / 2f else effectiveRadius.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = dashAlpha),
                        topLeft = Offset(half, half),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(
                            width = strokePx,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                        ),
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .semantics {
                this.role = Role.RadioButton
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        if (compactGrid) {
            // Grid simetris: teks selalu rata tengah tanpa bergeser, ikon centang rapi di pojok kanan atas
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = title,
                    style = ScrenaTheme.textScale.subheadline.copy(
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = fgColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn() + scaleIn(initialScale = 0.6f),
                exit = fadeOut() + scaleOut(targetScale = 0.6f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 7.dp, end = 7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(screeningWhiteButtonFg(isDark).copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = screeningWhiteButtonFg(isDark),
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        } else if (!hasLeading) {
            // Tombol penuh tanpa ikon kiri: teks selalu rata tengah simetris, centang overlay di kanan
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 16.dp,
                        vertical = if (isCompact) 14.dp else 13.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = ScrenaTheme.textScale.subheadline.copy(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = fgColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = ScrenaTheme.textScale.caption1.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp,
                            ),
                            color = subtitleColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                AnimatedVisibility(
                    visible = selected,
                    enter = fadeIn() + scaleIn(initialScale = 0.7f),
                    exit = fadeOut() + scaleOut(targetScale = 0.7f),
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(screeningWhiteButtonFg(isDark).copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = screeningWhiteButtonFg(isDark),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        } else {
            // Tombol dengan ikon organ / leading icon: rata kiri rapi sejajar lencana ikon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 16.dp,
                        vertical = if (isCompact) 14.dp else 13.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                if (leadingDrawableRes != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) screeningWhiteButtonFg(isDark).copy(alpha = 0.10f)
                                else Color.White.copy(alpha = 0.16f)
                            )
                            .border(
                                width = 0.8.dp,
                                color = if (selected) screeningWhiteButtonFg(isDark).copy(alpha = 0.22f)
                                else Color.White.copy(alpha = 0.28f),
                                shape = CircleShape,
                            ),
                    ) {
                        Icon(
                            painter = painterResource(leadingDrawableRes),
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                } else if (leadingIcon != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) screeningWhiteButtonFg(isDark).copy(alpha = 0.10f)
                                else Color.White.copy(alpha = 0.14f)
                            ),
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = fgColor.copy(alpha = if (selected) 1f else 0.92f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = ScrenaTheme.textScale.subheadline.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 20.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = fgColor,
                        textAlign = TextAlign.Start,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = ScrenaTheme.textScale.caption1.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp,
                            ),
                            color = subtitleColor,
                            textAlign = TextAlign.Start,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                AnimatedVisibility(
                    visible = selected,
                    enter = fadeIn() + scaleIn(initialScale = 0.7f),
                    exit = fadeOut() + scaleOut(targetScale = 0.7f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(screeningWhiteButtonFg(isDark).copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = screeningWhiteButtonFg(isDark),
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tombol utama putih solid dibungkus kapsul halo Apple Liquid Glass di atas kanvas biru skrining.
 */
@Composable
internal fun AestheticWhitePillButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "white_pill_scale",
    )
    val bgColor = if (enabled) Color.White else Color.White.copy(alpha = 0.28f)
    val fgColor = if (enabled) screeningWhiteButtonFg(isDark) else Color.White.copy(alpha = 0.72f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (enabled) 0.18f else 0.08f))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (enabled) 0.36f else 0.18f),
                shape = CircleShape,
            )
            .padding(5.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(bgColor)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                )
                .padding(horizontal = 20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = ScrenaTheme.textScale.subheadline.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Tombol sekunder kaca putih transparan berbentuk kapsul untuk aksi pelengkap di kanvas biru.
 */
@Composable
internal fun AestheticTranslucentPillButton(
    text: String,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "translucent_pill_scale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(width = 1.dp, color = Color.White.copy(alpha = 0.30f), shape = CircleShape)
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = ScrenaTheme.textScale.footnote.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Tombol lingkaran putih ikonik [ X / Batal ] di bagian bawah layar skrining.
 */
@Composable
internal fun AestheticWhiteCircleCancelButton(
    label: String = "Batal",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "circle_cancel_scale",
    )
    val fgColor = screeningWhiteButtonFg(isDark)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(60.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .semantics {
                this.contentDescription = label
                this.role = Role.Button
            },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(19.dp),
            )
            Text(
                text = label,
                style = ScrenaTheme.textScale.caption2.copy(
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = fgColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * Tombol kembali lingkaran kaca transparan untuk header kanvas biru (tanpa ripple abu-abu).
 */
@Composable
internal fun AestheticGlassBackButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "glass_back_scale",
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
            .background(Color.White.copy(alpha = 0.16f))
            .border(width = 1.dp, color = Color.White.copy(alpha = 0.30f), shape = CircleShape)
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(19.dp),
        )
    }
}

/**
 * Kartu bagian Apple Liquid Glass di atas kanvas biru skrining (menggantikan kotak putih pekat).
 */
@Composable
internal fun AestheticGlassSectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!title.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (icon != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.30f), CircleShape),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = ScrenaTheme.textScale.headline.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = ScrenaTheme.textScale.caption1.copy(lineHeight = 17.sp),
                                color = Color.White.copy(alpha = 0.80f),
                            )
                        }
                    }
                }
            }
            content()
        }
    }
}

/**
 * Chip pilihan Apple Liquid Glass di atas kanvas biru (transparan saat netral, putih solid saat aktif).
 */
@Composable
internal fun AestheticGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "glass_chip_scale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "glass_chip_bg",
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) screeningWhiteButtonFg(isDark) else Color.White,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "glass_chip_fg",
    )
    val borderColor = if (selected) Color.White else Color.White.copy(alpha = 0.30f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bgColor)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .semantics { this.selected = selected }
            .clickable(
                role = Role.RadioButton,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            style = ScrenaTheme.textScale.caption1.copy(
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fgColor,
            maxLines = 1,
        )
    }
}

/**
 * Input teks Apple Liquid Glass di atas kanvas biru skrining.
 */
@Composable
internal fun AestheticGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (focused) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.30f),
        animationSpec = ScrenaTheme.motion.fastTween(rememberReducedMotion()),
        label = "glass_field_border",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.Medium),
            color = Color.White.copy(alpha = 0.88f),
        )
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = if (focused) 0.20f else 0.14f))
                .border(width = if (focused) 1.4.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = ScrenaTheme.textScale.callout,
                    color = Color.White.copy(alpha = 0.56f),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = keyboardOptions,
                interactionSource = interactionSource,
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Baris centang Apple Liquid Glass di atas kanvas biru skrining (tanpa kotak putih kaku & tanpa ripple abu-abu).
 */
@Composable
internal fun AestheticGlassCheckRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.985f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "glass_check_scale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (checked) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "glass_check_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) Color.White.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.24f),
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "glass_check_border",
    )

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(width = if (checked) 1.3.dp else 0.9.dp, color = borderColor, shape = RoundedCornerShape(16.dp))
            .semantics {
                this.role = Role.Checkbox
                this.selected = checked
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                },
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(22.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (checked) Color.White else Color.Transparent)
                .border(
                    width = 1.6.dp,
                    color = if (checked) Color.White else Color.White.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(7.dp),
                ),
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = screeningWhiteButtonFg(isDark),
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = ScrenaTheme.textScale.subheadline.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = ScrenaTheme.textScale.caption1.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    ),
                    color = Color.White.copy(alpha = 0.82f),
                )
            }
        }
    }
}

/**
 * Callout informasi / peringatan bahaya bergaya Apple Liquid Glass di atas kanvas biru skrining.
 */
@Composable
internal fun AestheticGlassInfoBanner(
    message: String,
    isDanger: Boolean = false,
    title: String? = null,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (isDanger) Color(0xFF991B1B).copy(alpha = 0.52f) else Color.White.copy(alpha = 0.14f)
    val borderColor = if (isDanger) Color(0xFFFCA5A5).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.30f)
    val icon = if (isDanger) Icons.Outlined.ErrorOutline else Icons.Outlined.Info
    val accentTint = if (isDanger) Color(0xFFFECACA) else Color.White

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentTint,
            modifier = Modifier.padding(top = 2.dp).size(19.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = ScrenaTheme.textScale.subheadline.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                )
            }
            Text(
                text = message,
                style = ScrenaTheme.textScale.caption1.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                ),
                color = Color.White.copy(alpha = 0.92f),
            )
        }
    }
}
