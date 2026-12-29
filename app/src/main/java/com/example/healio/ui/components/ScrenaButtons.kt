package com.example.healio.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion

/**
 * Tombol utama berisi Cyan solid dengan feedback tekan halus (scale + haptic opsional) dan state loading.
 */
@Composable
fun ScrenaPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    height: Dp = ScrenaTheme.spacing.buttonHeight,
    pill: Boolean = false,
    fullWidth: Boolean = true,
    haptic: Boolean = true,
) {
    val reducedMotion = rememberReducedMotion()
    val hapticFeedback = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "primary_btn_scale",
    )
    val shape = RoundedCornerShape(if (pill) ScrenaTheme.radius.pill else ScrenaTheme.radius.button)

    Button(
        onClick = {
            if (haptic) hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        shape = shape,
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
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
        ButtonContent(
            text = text,
            loading = loading,
            leadingIcon = leadingIcon,
            spinnerColor = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

/**
 * Tombol sekunder tonal halus (latar tint Cyan lembut tanpa border keras).
 */
@Composable
fun ScrenaSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    height: Dp = ScrenaTheme.spacing.buttonHeight,
    pill: Boolean = false,
    fullWidth: Boolean = true,
) {
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "secondary_btn_scale",
    )
    val shape = RoundedCornerShape(if (pill) ScrenaTheme.radius.pill else ScrenaTheme.radius.button)

    FilledTonalButton(
        onClick = onClick,
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        shape = shape,
        elevation = ButtonDefaults.filledTonalButtonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
        ),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = ScrenaTheme.colors.cyanTint,
            contentColor = ScrenaTheme.colors.onCyanTint,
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
        ButtonContent(
            text = text,
            loading = loading,
            leadingIcon = leadingIcon,
            spinnerColor = ScrenaTheme.colors.onCyanTint,
        )
    }
}

/**
 * Tombol tersier berbasis teks dengan target sentuh minimal 48dp.
 */
@Composable
fun ScrenaTertiaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    contentColor: Color = MaterialTheme.colorScheme.primary,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(ScrenaTheme.radius.button),
        colors = ButtonDefaults.textButtonColors(contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = ScrenaTheme.spacing.md, vertical = ScrenaTheme.spacing.xs),
        modifier = modifier.defaultMinSize(minHeight = ScrenaTheme.spacing.minTouchTarget),
    ) {
        if (leadingIcon != null) {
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
    }
}

/**
 * Tombol destruktif / darurat:
 * - [solid] = true untuk aksi darurat kritis (Hubungi 119, Hapus Akun Permanen)
 * - [solid] = false untuk aksi destruktif sekunder (Keluar, Cabut Akses) dengan latar merah sangat lembut.
 */
@Composable
fun ScrenaDestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    solid: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    height: Dp = ScrenaTheme.spacing.buttonHeight,
    fullWidth: Boolean = true,
    haptic: Boolean = true,
) {
    val reducedMotion = rememberReducedMotion()
    val hapticFeedback = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "destructive_btn_scale",
    )
    val container = if (solid) ScrenaTheme.colors.dangerSolid else ScrenaTheme.colors.dangerBg
    val content = if (solid) Color.White else ScrenaTheme.colors.dangerFg

    Button(
        onClick = {
            if (haptic) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(ScrenaTheme.radius.button),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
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
        ButtonContent(
            text = text,
            loading = loading,
            leadingIcon = leadingIcon,
            spinnerColor = content,
        )
    }
}

/**
 * Tombol ikon bulat lembut (target sentuh 48dp, ikon outline 22dp).
 */
@Composable
fun ScrenaIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tintedBackground: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val bg = if (tintedBackground) ScrenaTheme.colors.surfaceSubtle else Color.Transparent
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = bg,
            contentColor = tint,
        ),
        modifier = modifier.size(ScrenaTheme.spacing.minTouchTarget),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(ScrenaTheme.iconSize.md),
        )
    }
}

@Composable
private fun ButtonContent(
    text: String,
    loading: Boolean,
    leadingIcon: ImageVector?,
    spinnerColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = spinnerColor,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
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
    }
}
