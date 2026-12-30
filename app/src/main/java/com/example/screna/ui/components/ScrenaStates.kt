package com.example.screna.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.screna.ui.theme.ScrenaTheme
import com.example.screna.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay

enum class ScrenaBadgeTone { CYAN, NEUTRAL, SUCCESS, WARNING, DANGER }

/**
 * Pill badge/tag ringan dengan tipografi caption1 SemiBold.
 */
@Composable
fun ScrenaPillBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: ScrenaBadgeTone = ScrenaBadgeTone.NEUTRAL,
    containerColor: Color? = null,
    contentColor: Color? = null,
) {
    val (defaultBg, defaultFg) = when (tone) {
        ScrenaBadgeTone.CYAN -> ScrenaTheme.colors.cyanTint to ScrenaTheme.colors.onCyanTint
        ScrenaBadgeTone.NEUTRAL -> ScrenaTheme.colors.surfaceSubtle to MaterialTheme.colorScheme.onSurfaceVariant
        ScrenaBadgeTone.SUCCESS -> ScrenaTheme.colors.successBg to ScrenaTheme.colors.successFg
        ScrenaBadgeTone.WARNING -> ScrenaTheme.colors.warnBg to ScrenaTheme.colors.warnFg
        ScrenaBadgeTone.DANGER -> ScrenaTheme.colors.dangerBg to ScrenaTheme.colors.dangerFg
    }
    Surface(
        shape = RoundedCornerShape(ScrenaTheme.radius.pill),
        color = containerColor ?: defaultBg,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = ScrenaTheme.textScale.caption1,
            color = contentColor ?: defaultFg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * Chip filter pill minimalis tanpa kotak abu-abu ripple saat diklik,
 * dengan spring press scale halus dan transisi warna lembut ala Apple.
 */
@Composable
fun ScrenaFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.95f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "chip_press_scale",
    )
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "chip_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "chip_fg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else ScrenaTheme.colors.hairline,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "chip_border",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { this.selected = selected }
            .clickable(
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(ScrenaTheme.radius.pill),
            color = bg,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = if (!selected && !ScrenaTheme.colors.isDark) 0.5.dp else 0.dp,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(ScrenaTheme.iconSize.xs),
                    )
                }
                Text(
                    text = label,
                    style = ScrenaTheme.textScale.caption1,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Baris toggle Switch bergaya iOS/Apple dengan warna aktif biru langit & tanpa kotak abu ripple.
 */
@Composable
fun ScrenaSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val rowBg by animateColorAsState(
        targetValue = if (pressed && enabled) ScrenaTheme.colors.surfaceSubTile else Color.Transparent,
        animationSpec = ScrenaTheme.motion.fastTween(rememberReducedMotion()),
        label = "switch_row_bg",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
            .defaultMinSize(minHeight = 56.dp)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
            ) { onCheckedChange(!checked) }
            .padding(horizontal = ScrenaTheme.spacing.md, vertical = ScrenaTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = ScrenaTheme.textScale.subheadline,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.surface,
                uncheckedTrackColor = ScrenaTheme.colors.surfaceSubtle,
                uncheckedBorderColor = ScrenaTheme.colors.hairline,
            ),
        )
    }
}

/**
 * Baris Checkbox aksesibel dengan area klik penuh & warna aktif Cyan.
 */
@Composable
fun ScrenaCheckRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bg by animateColorAsState(
        targetValue = when {
            checked -> ScrenaTheme.colors.surfaceTinted
            pressed && enabled -> ScrenaTheme.colors.surfaceSubTile
            else -> Color.Transparent
        },
        animationSpec = ScrenaTheme.motion.fastTween(rememberReducedMotion()),
        label = "check_row_bg",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ScrenaTheme.radius.sm))
            .background(bg)
            .defaultMinSize(minHeight = ScrenaTheme.spacing.minTouchTarget)
            .clickable(
                enabled = enabled,
                role = Role.Checkbox,
                interactionSource = interactionSource,
                indication = null,
            ) { onCheckedChange(!checked) }
            .padding(horizontal = ScrenaTheme.spacing.sm, vertical = ScrenaTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
    ) {
        Checkbox(
            checked = checked,
            enabled = enabled,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                uncheckedColor = ScrenaTheme.colors.textTertiary,
            ),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = ScrenaTheme.textScale.subheadline,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Progress bar ramping membulat (6dp) dengan transisi halus dan aksen Cyan cerah.
 */
@Composable
fun ScrenaProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = ScrenaTheme.colors.surfaceSubtle,
    height: Dp = 6.dp,
) {
    val reducedMotion = rememberReducedMotion()
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = ScrenaTheme.motion.standardTween(reducedMotion),
        label = "progress_bar",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(ScrenaTheme.radius.pill))
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(height)
                .clip(RoundedCornerShape(ScrenaTheme.radius.pill))
                .background(color),
        )
    }
}

/**
 * Slider bersih bertema Cyan (untuk katalog komponen reusable).
 */
@Composable
fun ScrenaSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
        enabled = enabled,
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = ScrenaTheme.colors.surfaceSubtle,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Dropdown menu minimalis dengan sudut 16dp dan latar surface bersih.
 */
@Composable
fun ScrenaDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(ScrenaTheme.radius.card - 2.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier,
        content = content,
    )
}

/**
 * Shimmer skeleton ringan — otomatis berhenti statis saat pengaturan reduce animations aktif.
 */
@Composable
fun ScrenaShimmerBox(
    modifier: Modifier = Modifier,
    radius: Dp = ScrenaTheme.radius.sm,
) {
    val reducedMotion = rememberReducedMotion()
    val base = ScrenaTheme.colors.surfaceSubtle
    val highlight = if (ScrenaTheme.colors.isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        Color.White
    }

    if (reducedMotion) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(radius))
                .background(base),
        )
        return
    }

    val transition = rememberInfiniteTransition(label = "shimmer_transition")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.48f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmer_pulse",
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(radius))
            .background(base.copy(alpha = pulseAlpha)),
    )
}

/** Kartu skeleton siap pakai untuk placeholder loading konten. */
@Composable
fun ScrenaSkeletonCard(modifier: Modifier = Modifier) {
    ScrenaCard(modifier = modifier) {
        ScrenaShimmerBox(modifier = Modifier.fillMaxWidth(0.45f).height(14.dp))
        ScrenaShimmerBox(modifier = Modifier.fillMaxWidth(0.85f).height(20.dp))
        ScrenaShimmerBox(modifier = Modifier.fillMaxWidth(0.65f).height(14.dp))
    }
}

/**
 * Tampilan Empty State ramah & lega (ikon outline dalam lingkaran tint Cyan + teks tenang + CTA opsional).
 */
@Composable
fun ScrenaEmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    ScrenaCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = ScrenaTheme.spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ScrenaTheme.colors.cyanTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(ScrenaTheme.iconSize.lg),
                )
            }
            Text(
                text = title,
                style = ScrenaTheme.textScale.title3,
                textAlign = TextAlign.Center,
            )
            Text(
                text = description,
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(Modifier.height(ScrenaTheme.spacing.xxs))
                ScrenaPrimaryButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

/**
 * Tampilan Error State yang tenang & jelas dengan opsi coba lagi.
 */
@Composable
fun ScrenaErrorState(
    title: String,
    message: String,
    onRetry: (() -> Unit)? = null,
    retryLabel: String? = null,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.CloudOff,
) {
    ScrenaCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = ScrenaTheme.spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ScrenaTheme.colors.dangerBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ScrenaTheme.colors.dangerFg,
                    modifier = Modifier.size(ScrenaTheme.iconSize.lg),
                )
            }
            Text(
                text = title,
                style = ScrenaTheme.textScale.title3,
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (onRetry != null && !retryLabel.isNullOrBlank()) {
                Spacer(Modifier.height(ScrenaTheme.spacing.xxs))
                ScrenaSecondaryButton(text = retryLabel, onClick = onRetry)
            }
        }
    }
}

/**
 * Wrapper animasi kemunculan item bertahap (ringan: fade + subtle slide 12dp).
 * Otomatis langsung tampil tanpa animasi bila pengaturan reduce animations aktif.
 */
@Composable
fun AnimatedEntrance(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    if (reducedMotion) {
        Box(modifier = modifier) { content() }
        return
    }
    var visible by remember { mutableStateOf(false) }
    val stepMs = ScrenaTheme.motion.staggerStepMs
    LaunchedEffect(Unit) {
        val delayMs = (index.coerceAtMost(6) * stepMs).toLong()
        if (delayMs > 0L) delay(delayMs)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = ScrenaTheme.motion.standardTween(false)) +
            slideInVertically(animationSpec = ScrenaTheme.motion.standardTween(false)) { it / 10 },
        modifier = modifier,
    ) {
        content()
    }
}
