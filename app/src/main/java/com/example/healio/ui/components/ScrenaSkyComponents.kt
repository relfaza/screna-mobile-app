package com.example.healio.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion

/**
 * Sapuan latar langit lembut (*atmospheric sky mist*) di bagian atas layar tab (K15).
 * Ringan tanpa blur berat, menjaga kontras konten tetap tinggi di Light & Dark Mode.
 */
@Composable
fun ScrenaSkyBackdrop(
    modifier: Modifier = Modifier,
    height: Dp = 220.dp,
) {
    val ext = ScrenaTheme.colors
    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to ext.skyMistTop,
                        0.52f to ext.skyMistMid,
                        1.0f to bg,
                    )
                )
            )
    )
}

/**
 * Avatar inisial bulat bersih (mis. "FR") untuk header Beranda & Profil (terinspirasi Ref 1 & 4).
 */
@Composable
fun ScrenaAvatarBadge(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    onSkyHero: Boolean = false,
) {
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "S" }
    }
    val container = if (onSkyHero) Color.White.copy(alpha = 0.22f) else ScrenaTheme.colors.skyTint
    val fg = if (onSkyHero) Color.White else ScrenaTheme.colors.onSkyTint
    val border = if (onSkyHero) BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)) else null

    Surface(
        shape = CircleShape,
        color = container,
        border = border,
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initials,
                style = ScrenaTheme.textScale.headline.copy(fontWeight = FontWeight.Bold),
                color = fg,
            )
        }
    }
}

/**
 * Tombol aksi utama berkontras tinggi **Obsidian Ink** (#181D24 di Light / #F2F6FC di Dark) — K15.
 * Memberikan bobot editorial dan mencegah kesan "semua serba biru" pada layar hero & onboarding.
 */
@Composable
fun ScrenaObsidianButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    height: Dp = ScrenaTheme.spacing.buttonHeight,
    pill: Boolean = true,
    fullWidth: Boolean = true,
) {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "obsidian_btn_scale",
    )
    val shape = RoundedCornerShape(if (pill) ScrenaTheme.radius.pill else ScrenaTheme.radius.button)
    val bg = ScrenaTheme.colors.obsidianBg
    val fg = ScrenaTheme.colors.obsidianFg

    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        shape = shape,
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = fg,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        ),
        contentPadding = PaddingValues(horizontal = ScrenaTheme.spacing.lg, vertical = ScrenaTheme.spacing.sm),
        modifier = modifier
            .let { if (fullWidth) it.fillMaxWidth() else it }
            .defaultMinSize(minHeight = height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        if (loading) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = fg,
                modifier = Modifier.size(ScrenaTheme.iconSize.sm),
            )
            Spacer(Modifier.width(ScrenaTheme.spacing.xs))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(ScrenaTheme.iconSize.sm),
            )
            Spacer(Modifier.width(ScrenaTheme.spacing.xs))
        }
        Text(
            text = text,
            style = ScrenaTheme.textScale.button,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!loading && trailingIcon != null) {
            Spacer(Modifier.width(ScrenaTheme.spacing.xs))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                modifier = Modifier.size(ScrenaTheme.iconSize.sm),
            )
        }
    }
}

@Immutable
data class ScrenaBentoItem(
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val isDanger: Boolean = false,
)

/**
 * Kartu Bento 2×2 menyatu dengan garis rambut tipis dan panah sudut ↗ (terinspirasi Chivo Ref 6–9).
 * Menciptakan ritme visual editorial tanpa menumpuk kartu identik ke bawah.
 */
@Composable
fun ScrenaBentoGridCard(
    headerTitle: String,
    headerBadge: String?,
    items: List<ScrenaBentoItem>,
    modifier: Modifier = Modifier,
) {
    val ext = ScrenaTheme.colors
    Surface(
        shape = RoundedCornerShape(ScrenaTheme.radius.card),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (ext.isDark) 0.dp else ScrenaTheme.elevation.subtle,
        border = if (ext.isDark) BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)) else null,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Bento
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScrenaTheme.spacing.lg, vertical = ScrenaTheme.spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = headerTitle,
                    style = ScrenaTheme.textScale.title3,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!headerBadge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(ScrenaTheme.radius.pill),
                        color = ext.surfaceSubTile,
                    ) {
                        Text(
                            text = headerBadge,
                            style = ScrenaTheme.textScale.caption1,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = ext.hairline)

            val rows = items.chunked(2)
            rows.forEachIndexed { rowIdx, rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    BentoCell(
                        item = rowItems[0],
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    if (rowItems.size > 1) {
                        VerticalDivider(
                            thickness = 0.7.dp,
                            color = ext.hairline,
                            modifier = Modifier.fillMaxHeight(),
                        )
                        BentoCell(
                            item = rowItems[1],
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
                if (rowIdx < rows.lastIndex) {
                    HorizontalDivider(thickness = 0.7.dp, color = ext.hairline)
                }
            }
        }
    }
}

@Composable
private fun BentoCell(
    item: ScrenaBentoItem,
    modifier: Modifier = Modifier,
) {
    val ext = ScrenaTheme.colors
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "bento_cell_scale",
    )
    val iconBg = if (item.isDanger) ext.dangerBg else ext.skyTint
    val iconTint = if (item.isDanger) ext.dangerFg else MaterialTheme.colorScheme.primary
    val arrowTint = if (item.isDanger) ext.dangerFg else ext.textTertiary

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = item.onClick,
            )
            .defaultMinSize(minHeight = 128.dp)
            .padding(ScrenaTheme.spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = item.eyebrow,
                style = ScrenaTheme.textScale.caption2,
                color = if (item.isDanger) ext.dangerFg else ext.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Outlined.NorthEast,
                contentDescription = null,
                tint = arrowTint,
                modifier = Modifier.size(15.dp),
            )
        }

        Spacer(Modifier.height(ScrenaTheme.spacing.xs))

        Text(
            text = item.title,
            style = ScrenaTheme.textScale.headline,
            color = if (item.isDanger) ext.dangerFg else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(ScrenaTheme.spacing.sm))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = item.subtitle,
                style = ScrenaTheme.textScale.caption1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Sub-tile informasi lembut di dalam kartu putih (terinspirasi Ref 1 & Ref 4).
 * Ideal untuk memasangkan Tanggal + Lokasi / Kategori / Koordinat secara sejajar.
 */
@Composable
fun ScrenaInfoSubTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(ScrenaTheme.radius.sm),
        color = ScrenaTheme.colors.surfaceSubTile,
        border = if (ScrenaTheme.colors.isDark) BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)) else null,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = ScrenaTheme.textScale.caption2,
                    color = ScrenaTheme.colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = value,
                    style = ScrenaTheme.textScale.subheadline,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Immutable
data class ScrenaStatTile(
    val icon: ImageVector,
    val value: String,
    val label: String,
)

/**
 * Baris 3 mini-statistik rapi bergaya Ref 5 (ikon outline + angka tebal + label kecil).
 */
@Composable
fun ScrenaStatTileRow(
    items: List<ScrenaStatTile>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
    ) {
        items.forEach { item ->
            Surface(
                shape = RoundedCornerShape(ScrenaTheme.radius.sm),
                color = ScrenaTheme.colors.surfaceSubTile,
                border = if (ScrenaTheme.colors.isDark) BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)) else null,
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                    )
                    Text(
                        text = item.value,
                        style = ScrenaTheme.textScale.headline,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.label,
                        style = ScrenaTheme.textScale.caption2,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Immutable
data class ScrenaSegmentOption(
    val label: String,
    val icon: ImageVector? = null,
)

/**
 * Kontrol segmen bergaya iOS (Segmented Control):
 * track kapsul netral lembut dengan thumb aktif melayang rapi dan animasi halus.
 */
@Composable
fun ScrenaIosSegmentedControl(
    options: List<ScrenaSegmentOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val trackBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFE5E5EA).copy(alpha = 0.78f)
    val thumbBg = if (isDark) Color(0xFF2C2C2E) else Color.White

    Surface(
        shape = RoundedCornerShape(ScrenaTheme.radius.pill),
        color = trackBg,
        border = if (isDark) BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)) else null,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, opt ->
                val active = index == selectedIndex
                val pillBg by animateColorAsState(
                    targetValue = if (active) thumbBg else Color.Transparent,
                    animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                    label = "seg_bg_$index",
                )
                val fg by animateColorAsState(
                    targetValue = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                    label = "seg_fg_$index",
                )

                Surface(
                    shape = RoundedCornerShape(ScrenaTheme.radius.pill),
                    color = pillBg,
                    shadowElevation = if (active && !isDark) 2.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(ScrenaTheme.radius.pill))
                        .semantics { selected = active }
                        .clickable(role = Role.Tab) {
                            if (!active) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (opt.icon != null) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = null,
                                tint = if (active) MaterialTheme.colorScheme.primary else fg,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = opt.label,
                            style = ScrenaTheme.textScale.caption1.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = fg,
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
 * Tombol ikon bundar bergaya kaca (Liquid Glass Circle Button) untuk navigasi Kembali / Tutup ala iOS.
 */
@Composable
fun ScrenaGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "glass_circle_scale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (isDark) Color(0xFF1C1C1E).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.84f))
            .border(
                width = 1.dp,
                color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.65f),
                shape = CircleShape,
            )
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick,
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
        )
    }
}
