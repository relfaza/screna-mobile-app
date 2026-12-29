package com.example.healio.ui.screening

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.healio.R
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.theme.ScrenaTheme

private data class AnatomyZone(
    val categoryCode: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
    val leftFrac: Float,
    val topFrac: Float,
    val widthFrac: Float,
    val heightFrac: Float,
    val dotXFrac: Float,
    val dotYFrac: Float,
)

private val ANATOMY_ZONES = listOf(
    AnatomyZone(
        categoryCode = "CHEST_EPIGASTRIC",
        titleRes = R.string.screening_anatomy_chest_title,
        descRes = R.string.screening_anatomy_chest_desc,
        leftFrac = 0.36f,
        topFrac = 0.42f,
        widthFrac = 0.26f,
        heightFrac = 0.115f,
        dotXFrac = 0.49f,
        dotYFrac = 0.48f,
    ),
    AnatomyZone(
        categoryCode = "ABDOMINAL_PAIN",
        titleRes = R.string.screening_anatomy_abdomen_title,
        descRes = R.string.screening_anatomy_abdomen_desc,
        leftFrac = 0.35f,
        topFrac = 0.55f,
        widthFrac = 0.28f,
        heightFrac = 0.12f,
        dotXFrac = 0.49f,
        dotYFrac = 0.61f,
    ),
    AnatomyZone(
        categoryCode = "DIARRHEA",
        titleRes = R.string.screening_anatomy_diarrhea_title,
        descRes = R.string.screening_anatomy_diarrhea_desc,
        leftFrac = 0.35f,
        topFrac = 0.685f,
        widthFrac = 0.27f,
        heightFrac = 0.115f,
        dotXFrac = 0.49f,
        dotYFrac = 0.74f,
    ),
    AnatomyZone(
        categoryCode = "CONSTIPATION",
        titleRes = R.string.screening_anatomy_constipation_title,
        descRes = R.string.screening_anatomy_constipation_desc,
        leftFrac = 0.455f,
        topFrac = 0.815f,
        widthFrac = 0.26f,
        heightFrac = 0.115f,
        dotXFrac = 0.585f,
        dotYFrac = 0.873f,
    ),
)

private const val ANATOMY_ASPECT_RATIO = 184f / 204f

/**
 * Panduan visual anatomi tubuh interaktif pada langkah "Keluhan utama apa yang dirasakan?".
 * Mengetuk zona pada gambar tubuh atau label di sisi kanan langsung men-toggle kategori keluhan terkait.
 */
@Composable
fun ComplaintAnatomyCard(
    selectedCategories: Set<String>,
    onToggleCategory: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val cardBg = if (isDark) MaterialTheme.colorScheme.surface else Color.White
    val zoneStyles = ANATOMY_ZONES.associate { it.categoryCode to complaintVisualStyle(it.categoryCode) }

    ScrenaCard(
        modifier = modifier,
        containerColor = cardBg,
        contentPadding = ScrenaTheme.spacing.sm,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Ilustrasi anatomi tubuh + highlight zona interaktif (bingkai halus agar menyatu di Dark Mode)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isDark) Color(0xFFF3F8FA) else Color.White,
                border = if (isDark) BorderStroke(1.dp, ScrenaTheme.colors.hairline) else null,
                modifier = Modifier
                    .weight(0.54f)
                    .aspectRatio(ANATOMY_ASPECT_RATIO),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val hit = findTappedAnatomyZone(
                                    tapXFrac = offset.x / size.width.coerceAtLeast(1),
                                    tapYFrac = offset.y / size.height.coerceAtLeast(1),
                                )
                                if (hit != null) onToggleCategory(hit)
                            }
                        },
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_complaint_anatomy),
                        contentDescription = stringResource(R.string.screening_anatomy_cd),
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.matchParentSize(),
                    )

                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val strokePx = 2.dp.toPx()
                        val dotRadius = 4.5.dp.toPx()

                        ANATOMY_ZONES.forEach { zone ->
                            if (zone.categoryCode in selectedCategories) {
                                val accent = zoneStyles[zone.categoryCode]?.accentBorder ?: Color(0xFF0891B2)
                                val rectSize = Size(w * zone.widthFrac, h * zone.heightFrac)
                                val radius = rectSize.height / 2f
                                drawRoundRect(
                                    color = accent.copy(alpha = 0.24f),
                                    topLeft = Offset(w * zone.leftFrac, h * zone.topFrac),
                                    size = rectSize,
                                    cornerRadius = CornerRadius(radius, radius),
                                )
                                drawRoundRect(
                                    color = accent,
                                    topLeft = Offset(w * zone.leftFrac, h * zone.topFrac),
                                    size = rectSize,
                                    cornerRadius = CornerRadius(radius, radius),
                                    style = Stroke(width = strokePx),
                                )
                                drawCircle(
                                    color = accent,
                                    radius = dotRadius,
                                    center = Offset(w * zone.dotXFrac, h * zone.dotYFrac),
                                )
                            }
                        }
                    }
                }
            }

            // Label interaktif sejajar dengan 4 garis penunjuk pada ilustrasi
            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .padding(top = 30.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ANATOMY_ZONES.forEach { zone ->
                    val isSelected = zone.categoryCode in selectedCategories
                    val style = zoneStyles.getValue(zone.categoryCode)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) style.tintBg else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, style.accentBorder.copy(alpha = 0.55f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .semantics { selected = isSelected }
                            .clickable(role = Role.Checkbox) { onToggleCategory(zone.categoryCode) },
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = stringResource(zone.titleRes),
                                style = ScrenaTheme.textScale.caption1.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (isSelected) style.accentFg else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(zone.descRes),
                                style = ScrenaTheme.textScale.caption2.copy(
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.screening_anatomy_hint),
            style = ScrenaTheme.textScale.caption2,
            color = ScrenaTheme.colors.textTertiary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/** Mengembalikan kode kategori keluhan bila titik sentuh (0..1) mengenai salah satu area anatomi. */
internal fun findTappedAnatomyZone(tapXFrac: Float, tapYFrac: Float): String? {
    val hitPadX = 0.06f
    val hitPadY = 0.025f
    return ANATOMY_ZONES.firstOrNull { z ->
        tapXFrac in (z.leftFrac - hitPadX)..(z.leftFrac + z.widthFrac + hitPadX) &&
            tapYFrac in (z.topFrac - hitPadY)..(z.topFrac + z.heightFrac + hitPadY)
    }?.categoryCode
}
