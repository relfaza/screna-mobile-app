package com.example.healio.ui.settings

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.healio.ui.components.ScrenaAvatarBadge
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion

/**
 * Avatar Liquid Glass yang mendukung foto lokal pengguna (hasil Android Photo Picker)
 * atau fallback inisial bersih dengan opsi lencana kamera kecil di sudut kanan bawah.
 */
@Composable
internal fun ProfileLiquidGlassAvatar(
    name: String,
    bitmap: Bitmap?,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
    onSkyHero: Boolean = true,
    showCameraBadge: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed && !reducedMotion) 0.95f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "profile_avatar_scale",
    )
    val outerBg = if (onSkyHero) Color.White.copy(alpha = 0.14f) else ScrenaTheme.colors.skyTint
    val outerBorder = if (onSkyHero) Color.White.copy(alpha = 0.44f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    val innerSize = size - 10.dp

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .let {
                if (onClick != null) {
                    it.clickable(
                        role = Role.Button,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    it
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(outerBg)
                .border(1.2.dp, outerBorder, CircleShape),
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Foto profil $name",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(innerSize)
                        .clip(CircleShape),
                )
            } else {
                ScrenaAvatarBadge(
                    name = name,
                    size = innerSize,
                    onSkyHero = onSkyHero,
                )
            }
        }
        if (showCameraBadge) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (onSkyHero) Color(0xFF1677C2).copy(alpha = 0.28f) else ScrenaTheme.colors.hairline,
                ),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(24.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = "Ubah foto profil",
                        tint = Color(0xFF0E5085),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}
