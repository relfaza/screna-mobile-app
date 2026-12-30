package com.example.screna.ui.screening

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.screna.R
import com.example.screna.domain.COMPLAINT_CATEGORIES
import com.example.screna.domain.ComplaintCategory
import com.example.screna.ui.components.ScrenaBadgeTone
import com.example.screna.ui.components.ScrenaPillBadge
import com.example.screna.ui.theme.ScrenaTheme
import com.example.screna.ui.theme.rememberReducedMotion

@Immutable
internal data class ComplaintVisualStyle(
    val icon: ImageVector,
    @param:DrawableRes val organIconRes: Int,
    @param:StringRes val regionBadgeRes: Int,
    val tintBg: Color,
    val accentFg: Color,
    val accentBorder: Color,
)

/**
 * Palet aksen harmonis per kategori keluhan (WCAG AA+ untuk Light & Dark Mode).
 * Dipakai bersama oleh [ComplaintAnatomyCard] dan [ComplaintOptionGrid] agar lokasi anatomi
 * dan kartu pilihan selalu terhubung secara visual.
 */
@Composable
internal fun complaintVisualStyle(code: String): ComplaintVisualStyle {
    val isDark = ScrenaTheme.colors.isDark
    return when (code) {
        "CHEST_EPIGASTRIC" -> ComplaintVisualStyle(
            icon = Icons.Rounded.LocalFireDepartment,
            organIconRes = R.drawable.ic_organ_esophagus_stomach,
            regionBadgeRes = R.string.screening_complaint_region_chest,
            tintBg = if (isDark) Color(0xFF331B12) else Color(0xFFFFF1E8),
            accentFg = if (isDark) Color(0xFFFB923C) else Color(0xFFC2410C),
            accentBorder = if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C),
        )
        "ABDOMINAL_PAIN" -> ComplaintVisualStyle(
            icon = Icons.Rounded.Bolt,
            organIconRes = R.drawable.ic_organ_abdomen_pain,
            regionBadgeRes = R.string.screening_complaint_region_abdomen,
            tintBg = if (isDark) Color(0xFF31220C) else Color(0xFFFEF3C7),
            accentFg = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
            accentBorder = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
        )
        "DIARRHEA" -> ComplaintVisualStyle(
            icon = Icons.Rounded.WaterDrop,
            organIconRes = R.drawable.ic_organ_intestine_diarrhea,
            regionBadgeRes = R.string.screening_complaint_region_diarrhea,
            tintBg = if (isDark) Color(0xFF0D2936) else Color(0xFFE0F4FA),
            accentFg = if (isDark) Color(0xFF38BDF8) else Color(0xFF0369A1),
            accentBorder = if (isDark) Color(0xFF22D3EE) else Color(0xFF0891B2),
        )
        "CONSTIPATION" -> ComplaintVisualStyle(
            icon = Icons.Rounded.HourglassBottom,
            organIconRes = R.drawable.ic_organ_colon_constipation,
            regionBadgeRes = R.string.screening_complaint_region_constipation,
            tintBg = if (isDark) Color(0xFF1D1F3B) else Color(0xFFEEF2FF),
            accentFg = if (isDark) Color(0xFF818CF8) else Color(0xFF4338CA),
            accentBorder = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5),
        )
        else -> ComplaintVisualStyle(
            icon = Icons.Rounded.MedicalServices,
            organIconRes = R.drawable.ic_organ_abdomen_pain,
            regionBadgeRes = R.string.screening_complaint_region_abdomen,
            tintBg = ScrenaTheme.colors.cyanTint,
            accentFg = MaterialTheme.colorScheme.primary,
            accentBorder = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Urutan grid 2×2 mengikuti urutan atas-ke-bawah diagram anatomi tubuh. */
private val ANATOMY_DISPLAY_ORDER = listOf(
    "CHEST_EPIGASTRIC",
    "ABDOMINAL_PAIN",
    "DIARRHEA",
    "CONSTIPATION",
)

/**
 * Grid bento 2×2 interaktif untuk memilih satu atau lebih keluhan utama pencernaan.
 */
@Composable
fun ComplaintOptionGrid(
    selectedCategories: Set<String>,
    onToggleCategory: (String) -> Unit,
    modifier: Modifier = Modifier,
    excludedCodes: Set<String> = emptySet(),
    singleSelect: Boolean = true,
    headerText: String? = null,
) {
    val ordered = remember(excludedCodes) {
        val byCode = COMPLAINT_CATEGORIES.associateBy { it.code }
        val primary = ANATOMY_DISPLAY_ORDER.mapNotNull { byCode[it] }
        val remaining = COMPLAINT_CATEGORIES.filter { it.code !in ANATOMY_DISPLAY_ORDER }
        (primary + remaining).filter { it.code !in excludedCodes }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = headerText ?: stringResource(R.string.screening_complaint_grid_header),
                style = ScrenaTheme.textScale.subheadline.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            ScrenaPillBadge(
                text = when {
                    selectedCategories.isEmpty() -> stringResource(
                        if (singleSelect) R.string.screening_complaint_pick_one_hint
                        else R.string.screening_complaint_pick_hint
                    )
                    singleSelect -> stringResource(R.string.screening_complaint_cd_selected)
                    else -> stringResource(R.string.screening_complaint_selected_count, selectedCategories.size)
                },
                tone = if (selectedCategories.isEmpty()) ScrenaBadgeTone.NEUTRAL else ScrenaBadgeTone.CYAN,
            )
        }

        ordered.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            ) {
                pair.forEach { cat ->
                    ComplaintBentoTile(
                        category = cat,
                        selected = cat.code in selectedCategories,
                        onClick = { onToggleCategory(cat.code) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ComplaintBentoTile(
    category: ComplaintCategory,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = complaintVisualStyle(category.code)
    val isDark = ScrenaTheme.colors.isDark
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.97f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "complaint_tile_scale",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) style.accentBorder else ScrenaTheme.colors.hairline,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "complaint_tile_border",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "complaint_tile_border_w",
    )
    val iconContainerColor by animateColorAsState(
        targetValue = if (selected) style.accentBorder else style.tintBg,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "complaint_icon_bg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) Color.White else style.accentFg,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "complaint_icon_fg",
    )
    val cardElevation by animateDpAsState(
        targetValue = when {
            isDark -> 0.dp
            selected -> 5.dp
            else -> 1.5.dp
        },
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "complaint_tile_elev",
    )

    val tileShape = RoundedCornerShape(ScrenaTheme.radius.sm)
    val baseSurface = MaterialTheme.colorScheme.surface
    val selectedBg = ScrenaTheme.colors.cyanTint

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = tileShape,
        color = if (selected) selectedBg else baseSurface,
        border = BorderStroke(if (selected) 1.5.dp else borderWidth, if (selected) MaterialTheme.colorScheme.primary else borderColor),
        shadowElevation = cardElevation,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                role = Role.Checkbox
                this.selected = selected
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Baris atas: badge ikon medis + indikator centang melingkar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(style.organIconRes),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (selected) style.accentBorder else Color.Transparent)
                        .border(
                            width = if (selected) 0.dp else 1.5.dp,
                            color = if (selected) Color.Transparent else ScrenaTheme.colors.hairline,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = selected,
                        enter = fadeIn(ScrenaTheme.motion.fastTween(reducedMotion)) +
                            scaleIn(ScrenaTheme.motion.fastTween(reducedMotion), initialScale = 0.6f),
                        exit = fadeOut(ScrenaTheme.motion.fastTween(reducedMotion)) +
                            scaleOut(ScrenaTheme.motion.fastTween(reducedMotion), targetScale = 0.6f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.screening_complaint_cd_selected),
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            // Judul keluhan + pill lokasi anatomi (lineHeight lega agar huruf i/y/g/p tidak pernah terpotong)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = category.label,
                    style = ScrenaTheme.textScale.headline.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (selected) style.accentFg else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = style.tintBg,
                ) {
                    Text(
                        text = stringResource(style.regionBadgeRes),
                        style = ScrenaTheme.textScale.caption2.copy(
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = style.accentFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Deskripsi ringkas gejala khas dengan lineHeight lega
            Text(
                text = category.hint,
                style = ScrenaTheme.textScale.caption1.copy(
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
