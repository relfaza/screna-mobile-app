package com.example.healio.ui.components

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion

/**
 * Kartu bersih tanpa border keras — menggunakan kontras surface + kedalaman lembut & sudut 18dp.
 */
@Composable
fun ScrenaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    radius: Dp = ScrenaTheme.radius.card,
    contentPadding: Dp = ScrenaTheme.spacing.cardPadding,
    tonalElevation: Dp = ScrenaTheme.elevation.none,
    shadowElevation: Dp = if (ScrenaTheme.colors.isDark) 0.dp else ScrenaTheme.elevation.subtle,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "card_scale",
    )
    val shape = RoundedCornerShape(radius)
    val cardBorder = BorderStroke(1.dp, ScrenaTheme.colors.hairline)

    if (onClick != null) {
        val pressAlpha by animateFloatAsState(
            targetValue = if (pressed && !reducedMotion) 0.94f else 1f,
            animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
            label = "card_alpha",
        )
        Surface(
            shape = shape,
            color = containerColor,
            border = cardBorder,
            tonalElevation = tonalElevation,
            shadowElevation = shadowElevation,
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = pressAlpha
                }
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                content = content,
            )
        }
    } else {
        Surface(
            shape = shape,
            color = containerColor,
            border = cardBorder,
            tonalElevation = tonalElevation,
            shadowElevation = shadowElevation,
            modifier = modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                content = content,
            )
        }
    }
}

/**
 * Kartu dengan tint Cyan sangat lembut (mis. pilihan aktif atau sorotan tenang).
 */
@Composable
fun ScrenaTintedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = ScrenaTheme.spacing.cardPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScrenaCard(
        modifier = modifier,
        onClick = onClick,
        containerColor = ScrenaTheme.colors.surfaceTinted,
        shadowElevation = 0.dp,
        contentPadding = contentPadding,
        content = content,
    )
}

/**
 * Kartu Hero dengan 1 warna biru solid lembut (tanpa gradasi).
 */
@Composable
fun ScrenaHeroCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = ScrenaTheme.spacing.lg,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(ScrenaTheme.radius.heroCard)
    val baseMod = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(ScrenaTheme.colors.heroGradientStart)
        .let {
            if (onClick != null) {
                val heroInteraction = remember { MutableInteractionSource() }
                it.clickable(interactionSource = heroInteraction, indication = null, onClick = onClick)
            } else {
                it
            }
        }

    Column(
        modifier = baseMod.padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
        content = content,
    )
}

/**
 * Bagian daftar terkelompok ala iOS Settings: judul kecil tenang di atas kartu 18dp.
 */
@Composable
fun ScrenaGroupedSection(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = ScrenaTheme.textScale.caption1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = ScrenaTheme.spacing.xxs)
                    .semantics { heading() },
            )
        }
        Surface(
            shape = RoundedCornerShape(ScrenaTheme.radius.card),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ScrenaTheme.colors.hairline),
            shadowElevation = if (ScrenaTheme.colors.isDark) 0.dp else ScrenaTheme.elevation.subtle,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

/**
 * Baris menu di dalam [ScrenaGroupedSection] dengan ikon dalam wadah tint lembut & target sentuh >= 56dp.
 */
@Composable
fun ScrenaListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    destructive: Boolean = false,
    showDividerBelow: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val iconTint = if (destructive) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.primary
    val iconBg = if (destructive) ScrenaTheme.colors.dangerBg else ScrenaTheme.colors.cyanTint
    val titleColor = if (destructive) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.onSurface

    val rowInteraction = remember { MutableInteractionSource() }
    val rowPressed by rowInteraction.collectIsPressedAsState()
    val rowBg by animateColorAsState(
        targetValue = if (rowPressed) ScrenaTheme.colors.surfaceSubTile else Color.Transparent,
        animationSpec = ScrenaTheme.motion.fastTween(rememberReducedMotion()),
        label = "list_row_bg",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .clickable(
                    interactionSource = rowInteraction,
                    indication = null,
                    onClick = onClick,
                )
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = ScrenaTheme.spacing.md, vertical = ScrenaTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
        ) {
            if (leadingIcon != null) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = ScrenaTheme.textScale.subheadline,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = ScrenaTheme.textScale.footnote,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                trailing()
            } else {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = ScrenaTheme.colors.textTertiary,
                    modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                )
            }
        }
        if (showDividerBelow) {
            HorizontalDivider(
                thickness = 0.6.dp,
                color = ScrenaTheme.colors.hairline,
                modifier = Modifier.padding(
                    start = if (leadingIcon != null) 64.dp else ScrenaTheme.spacing.md,
                    end = ScrenaTheme.spacing.md,
                ),
            )
        }
    }
}

enum class ScrenaBannerTone { INFO, SUCCESS, WARNING, DANGER }

/**
 * Banner status/informasi seragam (Info, Success, Warning, Danger).
 * Gunakan [compact] = true untuk banner status offline / sinkronisasi agar ringkas dan tidak memakan tinggi berlebih.
 */
@Composable
fun ScrenaBanner(
    message: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    tone: ScrenaBannerTone = ScrenaBannerTone.INFO,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionEnabled: Boolean = true,
    compact: Boolean = false,
) {
    val (bg, fg, defaultIcon) = when (tone) {
        ScrenaBannerTone.INFO -> Triple(ScrenaTheme.colors.infoBg, ScrenaTheme.colors.infoFg, Icons.Outlined.Info)
        ScrenaBannerTone.SUCCESS -> Triple(ScrenaTheme.colors.successBg, ScrenaTheme.colors.successFg, Icons.Outlined.CheckCircle)
        ScrenaBannerTone.WARNING -> Triple(ScrenaTheme.colors.warnBg, ScrenaTheme.colors.warnFg, Icons.Outlined.WarningAmber)
        ScrenaBannerTone.DANGER -> Triple(ScrenaTheme.colors.dangerBg, ScrenaTheme.colors.dangerFg, Icons.Outlined.ErrorOutline)
    }

    val hPad = if (compact) 14.dp else ScrenaTheme.spacing.md
    val vPad = if (compact) 10.dp else 12.dp
    val cornerRadius = if (compact) ScrenaTheme.radius.sm else ScrenaTheme.radius.card - 4.dp

    Surface(
        color = bg,
        shape = RoundedCornerShape(cornerRadius),
        border = if (ScrenaTheme.colors.isDark) BorderStroke(1.dp, fg.copy(alpha = 0.16f)) else null,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = hPad, vertical = vPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else ScrenaTheme.spacing.sm),
        ) {
            Icon(
                imageVector = icon ?: defaultIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(if (compact) 18.dp else ScrenaTheme.iconSize.sm),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        style = ScrenaTheme.textScale.subheadline,
                        color = fg,
                    )
                }
                Text(
                    text = message,
                    style = if (compact) ScrenaTheme.textScale.caption1 else ScrenaTheme.textScale.footnote,
                    color = fg,
                )
            }
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(Modifier.width(ScrenaTheme.spacing.xxs))
                TextButton(
                    onClick = onAction,
                    enabled = actionEnabled,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 36.dp),
                ) {
                    Text(
                        text = actionLabel,
                        style = ScrenaTheme.textScale.caption1,
                        color = fg,
                    )
                }
            }
        }
    }
}
