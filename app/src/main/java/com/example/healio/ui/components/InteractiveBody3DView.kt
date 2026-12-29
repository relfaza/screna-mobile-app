package com.example.healio.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.healio.R
import com.example.healio.domain.engine.PainLocationOption
import com.example.healio.domain.engine.ScreeningPathwayCatalog
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion
import kotlin.math.hypot

/**
 * Mode tampilan terpusat untuk [InteractiveBody3DView] agar seluruh layar anatomi Screna
 * memiliki gaya 3D klinis, pencahayaan, dan interaksi sentuh yang 100% seragam.
 */
enum class Body3DViewMode {
    /** Langkah 1/4: Torso depan lengkap dengan 4 hotspot keluhan utama & label callout kanan. */
    TORSO_OVERVIEW,

    /** Langkah 3/4: Peta abdomen terfokus dengan 5 zona nyeri interaktif & kapsul Kanan/Kiri. */
    ABDOMEN_MAP,

    /** Halaman Hasil (S5/S6), Detail Riwayat (S7), dan Detail Edukasi: ringkasan anatomi 3D non-interaktif. */
    READONLY_SUMMARY,
}

/**
 * Spesifikasi hotspot torso 3D yang siap dihubungkan ke 3D viewer (.glb / Filament) di masa depan.
 */
@Immutable
data class Body3DTorsoHotspot(
    val categoryCode: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
    val xFrac: Float,
    val yFrac: Float,
    val calloutYFrac: Float,
)

val BODY_3D_TORSO_HOTSPOTS = listOf(
    Body3DTorsoHotspot(
        categoryCode = ScreeningPathwayCatalog.CAT_CHEST,
        titleRes = R.string.screening_anatomy_chest_title,
        descRes = R.string.screening_anatomy_chest_desc,
        xFrac = 0.49f,
        yFrac = 0.45f,
        calloutYFrac = 0.17f,
    ),
    Body3DTorsoHotspot(
        categoryCode = ScreeningPathwayCatalog.CAT_ABDOMINAL,
        titleRes = R.string.screening_anatomy_abdomen_title,
        descRes = R.string.screening_anatomy_abdomen_desc,
        xFrac = 0.49f,
        yFrac = 0.59f,
        calloutYFrac = 0.41f,
    ),
    Body3DTorsoHotspot(
        categoryCode = ScreeningPathwayCatalog.CAT_DIARRHEA,
        titleRes = R.string.screening_anatomy_diarrhea_title,
        descRes = R.string.screening_anatomy_diarrhea_desc,
        xFrac = 0.49f,
        yFrac = 0.73f,
        calloutYFrac = 0.65f,
    ),
    Body3DTorsoHotspot(
        categoryCode = ScreeningPathwayCatalog.CAT_CONSTIPATION,
        titleRes = R.string.screening_anatomy_constipation_title,
        descRes = R.string.screening_anatomy_constipation_desc,
        xFrac = 0.58f,
        yFrac = 0.85f,
        calloutYFrac = 0.88f,
    ),
)

/**
 * Mengembalikan kode kategori keluhan terdekat pada viewport torso 3D (koordinat ternormalisasi 0..1).
 */
fun findNearestBody3DTorsoHotspot(tapXFrac: Float, tapYFrac: Float): String? {
    val nearest = BODY_3D_TORSO_HOTSPOTS.minByOrNull { spot ->
        hypot((tapXFrac - spot.xFrac).toDouble(), (tapYFrac - spot.yFrac).toDouble())
    } ?: return null
    val dist = hypot((tapXFrac - nearest.xFrac).toDouble(), (tapYFrac - nearest.yFrac).toDouble())
    return if (dist <= 0.24) nearest.categoryCode else null
}

/**
 * Mencocokkan teks lokasi nyeri tersimpan (mis. dari hasil skrining / riwayat) ke [PainLocationOption].
 */
fun parsePainLocationLabel(label: String?): PainLocationOption? {
    if (label.isNullOrBlank()) return null
    val normalized = label.trim().lowercase()
    return PainLocationOption.entries.firstOrNull { opt ->
        opt.label.lowercase() == normalized || opt.name.lowercase() == normalized
    } ?: when {
        "kanan bawah" in normalized || "rlq" in normalized -> PainLocationOption.RLQ
        "kiri bawah" in normalized || "llq" in normalized -> PainLocationOption.LLQ
        "ulu hati" in normalized || "epigas" in normalized || "atas tengah" in normalized -> PainLocationOption.EPIGASTRIC
        "pusar" in normalized || "umbil" in normalized -> PainLocationOption.UMBILICAL
        "menyebar" in normalized || "seluruh" in normalized || "diffuse" in normalized -> PainLocationOption.DIFFUSE
        else -> null
    }
}

/**
 * Data hasil pemetaan visual anatomi read-only dari informasi keluhan, dugaan penyakit, atau lokasi nyeri.
 * Pure presentation helper tanpa mengubah logika medis.
 */
@Immutable
data class Body3DAnatomySummary(
    val categories: Set<String>,
    val painLocation: PainLocationOption?,
    val focusBadge: String,
    val description: String,
)

fun resolveAnatomySummary(
    primaryCategory: String? = null,
    secondaryCategory: String? = null,
    complaintLabel: String? = null,
    diseaseCode: String? = null,
    painLocationLabel: String? = null,
    positiveAnswerCodes: Set<String> = emptySet(),
): Body3DAnatomySummary? {
    val categories = linkedSetOf<String>()
    primaryCategory?.takeIf { it.isNotBlank() }?.let { categories.add(it) }
    secondaryCategory?.takeIf { it.isNotBlank() }?.let { categories.add(it) }

    val lowerComplaint = complaintLabel?.lowercase().orEmpty()
    if (categories.isEmpty() && lowerComplaint.isNotBlank()) {
        if ("dada" in lowerComplaint || "ulu hati" in lowerComplaint || "gerd" in lowerComplaint || "maag" in lowerComplaint) {
            categories.add(ScreeningPathwayCatalog.CAT_CHEST)
        }
        if ("nyeri perut" in lowerComplaint || "apendis" in lowerComplaint || "kanan bawah" in lowerComplaint) {
            categories.add(ScreeningPathwayCatalog.CAT_ABDOMINAL)
        }
        if ("diare" in lowerComplaint || "bab cair" in lowerComplaint) {
            categories.add(ScreeningPathwayCatalog.CAT_DIARRHEA)
        }
        if ("sembelit" in lowerComplaint || "sulit bab" in lowerComplaint || "konstipasi" in lowerComplaint) {
            categories.add(ScreeningPathwayCatalog.CAT_CONSTIPATION)
        }
    }

    var painLoc = parsePainLocationLabel(painLocationLabel)
    if (painLoc == null && "G14" in positiveAnswerCodes) {
        painLoc = PainLocationOption.RLQ
        categories.add(ScreeningPathwayCatalog.CAT_ABDOMINAL)
    }

    when (diseaseCode?.uppercase()) {
        "P01" -> {
            if (categories.isEmpty()) categories.add(ScreeningPathwayCatalog.CAT_CHEST)
            if (painLoc == null) painLoc = PainLocationOption.EPIGASTRIC
            return Body3DAnatomySummary(
                categories = categories,
                painLocation = painLoc,
                focusBadge = "Dada & Ulu Hati",
                description = "Area khas sensasi terbakar di belakang tulang dada (heartburn) dan naiknya asam lambung ke kerongkongan.",
            )
        }
        "P02" -> {
            if (categories.isEmpty()) categories.add(ScreeningPathwayCatalog.CAT_CHEST)
            if (painLoc == null) painLoc = PainLocationOption.EPIGASTRIC
            return Body3DAnatomySummary(
                categories = categories,
                painLocation = painLoc,
                focusBadge = "Ulu Hati (Perut Atas Tengah)",
                description = "Area lambung di bawah tulang dada tempat nyeri perih, kembung, dan cepat kenyang biasanya dirasakan.",
            )
        }
        "P03" -> {
            if (categories.isEmpty()) categories.add(ScreeningPathwayCatalog.CAT_DIARRHEA)
            if (painLoc == null) painLoc = PainLocationOption.UMBILICAL
            return Body3DAnatomySummary(
                categories = categories,
                painLocation = painLoc,
                focusBadge = "Perut Tengah & Usus",
                description = "Area saluran usus tempat kram melilit dan peningkatan gerakan usus saat buang air besar cair berlangsung.",
            )
        }
        "P04" -> {
            if (categories.isEmpty()) categories.add(ScreeningPathwayCatalog.CAT_CONSTIPATION)
            if (painLoc == null) painLoc = PainLocationOption.LLQ
            return Body3DAnatomySummary(
                categories = categories,
                painLocation = painLoc,
                focusBadge = "Perut Kiri Bawah & Usus Besar",
                description = "Area kolon bagian bawah tempat rasa penuh, begah, atau tidak tuntas saat buang air besar sering terasa.",
            )
        }
        "P05" -> {
            categories.add(ScreeningPathwayCatalog.CAT_ABDOMINAL)
            painLoc = PainLocationOption.RLQ
            return Body3DAnatomySummary(
                categories = categories,
                painLocation = painLoc,
                focusBadge = "Perut Kanan Bawah (Titik Apendiks)",
                description = "Area khas nyeri usus buntu yang sering berawal di sekitar pusar lalu menetap tajam di kuadran kanan bawah.",
            )
        }
    }

    if (categories.isEmpty() && painLoc == null) return null

    val badge = painLoc?.label ?: when {
        ScreeningPathwayCatalog.CAT_ABDOMINAL in categories -> "Area Nyeri Perut"
        ScreeningPathwayCatalog.CAT_CHEST in categories -> "Dada / Ulu Hati"
        ScreeningPathwayCatalog.CAT_DIARRHEA in categories -> "Area Usus (Perut Bawah)"
        ScreeningPathwayCatalog.CAT_CONSTIPATION in categories -> "Usus Besar (Perut Bawah)"
        else -> complaintLabel ?: "Area Pencernaan"
    }
    val desc = painLoc?.hint ?: when {
        ScreeningPathwayCatalog.CAT_CHEST in categories -> "Keluhan utama terfokus pada area bawah tulang dada hingga perut atas tengah."
        ScreeningPathwayCatalog.CAT_ABDOMINAL in categories -> "Keluhan utama terfokus pada rongga perut dan kuadran abdomen."
        ScreeningPathwayCatalog.CAT_DIARRHEA in categories -> "Keluhan utama berkaitan dengan saluran usus dan pola buang air besar cair."
        ScreeningPathwayCatalog.CAT_CONSTIPATION in categories -> "Keluhan utama berkaitan dengan usus besar bagian bawah dan kesulitan BAB."
        else -> "Sorotan area tubuh sesuai keluhan utama yang dilaporkan pada sesi skrining ini."
    }

    return Body3DAnatomySummary(
        categories = categories,
        painLocation = painLoc,
        focusBadge = badge,
        description = desc,
    )
}

/**
 * Komponen terpusat visualisasi anatomi 3D modern bergaya Apple (iOS Health / VisionOS).
 * Mendukung 3 mode seragam: [Body3DViewMode.TORSO_OVERVIEW], [Body3DViewMode.ABDOMEN_MAP],
 * dan [Body3DViewMode.READONLY_SUMMARY].
 */
@Composable
fun InteractiveBody3DView(
    mode: Body3DViewMode,
    modifier: Modifier = Modifier,
    selectedCategories: Set<String> = emptySet(),
    onToggleCategory: ((String) -> Unit)? = null,
    selectedPainLocation: PainLocationOption? = null,
    onSelectPainLocation: ((PainLocationOption) -> Unit)? = null,
    summaryTitle: String? = null,
    summarySubtitle: String? = null,
    summaryBadge: String? = null,
) {
    when (mode) {
        Body3DViewMode.TORSO_OVERVIEW -> TorsoOverview3DCard(
            selectedCategories = selectedCategories,
            onToggleCategory = onToggleCategory ?: {},
            modifier = modifier,
        )
        Body3DViewMode.ABDOMEN_MAP -> AbdomenMap3DCard(
            selected = selectedPainLocation,
            onSelect = onSelectPainLocation ?: {},
            modifier = modifier,
        )
        Body3DViewMode.READONLY_SUMMARY -> ReadonlyAnatomySummary3DCard(
            selectedCategories = selectedCategories,
            selectedPainLocation = selectedPainLocation,
            title = summaryTitle,
            subtitle = summarySubtitle,
            badge = summaryBadge,
            modifier = modifier,
        )
    }
}

@Immutable
private data class Body3DPalette(
    val studioBgTop: Color,
    val studioBgBottom: Color,
    val gridColor: Color,
    val shadowEdge: Color,
    val baseFill: Color,
    val specularHighlight: Color,
    val midFill: Color,
    val rimLight: Color,
    val outlineColor: Color,
    val landmarkLine: Color,
    val landmarkHighlight: Color,
    val floorShadow: Color,
    val neutralPin: Color,
    val activePinStart: Color,
    val activePinEnd: Color,
)

private fun body3DPalette(isDark: Boolean): Body3DPalette = if (isDark) {
    // Dark Mode: gradasi #334155 -> #1E293B, highlight #475569, outline #64748B
    Body3DPalette(
        studioBgTop = Color(0xFF1A2433),
        studioBgBottom = Color(0xFF0F172A),
        gridColor = Color(0xFF64748B).copy(alpha = 0.14f),
        shadowEdge = Color(0xFF1E293B),
        baseFill = Color(0xFF334155),
        specularHighlight = Color(0xFF475569),
        midFill = Color(0xFF283548),
        rimLight = Color(0xFF64748B),
        outlineColor = Color(0xFF64748B),
        landmarkLine = Color(0xFF64748B).copy(alpha = 0.65f),
        landmarkHighlight = Color(0xFF94A3B8).copy(alpha = 0.28f),
        floorShadow = Color.Black.copy(alpha = 0.45f),
        neutralPin = Color(0xFF0EA5E9),
        activePinStart = Color(0xFFF97316),
        activePinEnd = Color(0xFFEF4444),
    )
} else {
    // Light Mode: gradasi biru-perak berdimensi #E2E8F0 -> #CBD5E1, specular #F8FAFC, outline presisi #94A3B8
    Body3DPalette(
        studioBgTop = Color(0xFFF8FAFC),
        studioBgBottom = Color(0xFFEAF1F8),
        gridColor = Color(0xFF94A3B8).copy(alpha = 0.14f),
        shadowEdge = Color(0xFFCBD5E1),
        baseFill = Color(0xFFE2E8F0),
        specularHighlight = Color(0xFFF8FAFC),
        midFill = Color(0xFFD7E1EC),
        rimLight = Color(0xFFF1F5F9),
        outlineColor = Color(0xFF94A3B8),
        landmarkLine = Color(0xFF94A3B8).copy(alpha = 0.72f),
        landmarkHighlight = Color(0xFFF8FAFC).copy(alpha = 0.85f),
        floorShadow = Color(0xFF64748B).copy(alpha = 0.18f),
        neutralPin = Color(0xFF0EA5E9),
        activePinStart = Color(0xFFF97316),
        activePinEnd = Color(0xFFEF4444),
    )
}

@Composable
private fun TorsoOverview3DCard(
    selectedCategories: Set<String>,
    onToggleCategory: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val palette = body3DPalette(isDark)
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val pulse = rememberAnatomy3DPulse(reducedMotion)
    val anatomyCd = stringResource(R.string.screening_anatomy_cd)

    val studioBg = Brush.radialGradient(colors = listOf(palette.studioBgTop, palette.studioBgBottom))
    val activeScales = BODY_3D_TORSO_HOTSPOTS.associate { spot ->
        val isActive = spot.categoryCode in selectedCategories
        val scale by animateFloatAsState(
            targetValue = if (isActive) 1.15f else 1.0f,
            animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
            label = "torso_pin_scale_${spot.categoryCode}",
        )
        spot.categoryCode to scale
    }

    ScrenaCard(
        modifier = modifier,
        contentPadding = ScrenaTheme.spacing.md,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Viewport Torso 3D Matte/Translucent Klinis (kiri 54%)
            Box(
                modifier = Modifier
                    .weight(0.54f)
                    .aspectRatio(0.82f)
                    .clip(RoundedCornerShape(ScrenaTheme.radius.sm))
                    .background(studioBg)
                    .border(
                        width = 1.dp,
                        color = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE2E8F0),
                        shape = RoundedCornerShape(ScrenaTheme.radius.sm),
                    )
                    .semantics { contentDescription = anatomyCd }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val x = offset.x / size.width.coerceAtLeast(1)
                            val y = offset.y / size.height.coerceAtLeast(1)
                            val hit = findNearestBody3DTorsoHotspot(x, y)
                            if (hit != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleCategory(hit)
                            }
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawClinicalStudioGrid(palette)
                    drawSculpted3DTorso(palette)

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    BODY_3D_TORSO_HOTSPOTS.forEach { spot ->
                        val active = spot.categoryCode in selectedCategories
                        val pinCenter = Offset(size.width * spot.xFrac, size.height * spot.yFrac)
                        val calloutEnd = Offset(size.width * 0.97f, size.height * spot.calloutYFrac)
                        val elbow = Offset(size.width * 0.80f, size.height * spot.calloutYFrac)

                        val lineColor = if (active) {
                            palette.activePinStart.copy(alpha = 0.90f)
                        } else {
                            palette.neutralPin.copy(alpha = if (isDark) 0.42f else 0.48f)
                        }
                        val leaderPath = Path().apply {
                            moveTo(pinCenter.x, pinCenter.y)
                            lineTo(elbow.x, elbow.y)
                            lineTo(calloutEnd.x, calloutEnd.y)
                        }
                        drawPath(
                            path = leaderPath,
                            color = lineColor,
                            style = Stroke(
                                width = if (active) 1.6.dp.toPx() else 1.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = if (active) null else dashEffect,
                            ),
                        )

                        drawPulsing3DHotspot(
                            center = pinCenter,
                            active = active,
                            pulse = pulse,
                            scaleFactor = activeScales[spot.categoryCode] ?: 1f,
                            palette = palette,
                        )
                    }
                }

                // Kapsul orientasi Kanan / Kiri gaya Apple Liquid Glass di pojok bawah viewport
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    LiquidGlassOrientationPill(
                        text = stringResource(R.string.screening_pain_side_right_short),
                        isDark = isDark,
                        compact = true,
                    )
                    LiquidGlassOrientationPill(
                        text = stringResource(R.string.screening_pain_side_left_short),
                        isDark = isDark,
                        compact = true,
                    )
                }
            }

            // Label callout kanan interaktif dengan lineHeight lega agar huruf i/y tidak terpotong
            Column(
                modifier = Modifier.weight(0.46f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BODY_3D_TORSO_HOTSPOTS.forEach { spot ->
                    val isSelected = spot.categoryCode in selectedCategories
                    val itemScale by animateFloatAsState(
                        targetValue = if (isSelected && !reducedMotion) 1.015f else 1f,
                        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
                        label = "callout_scale_${spot.categoryCode}",
                    )
                    val bg by animateColorAsState(
                        targetValue = when {
                            isSelected && isDark -> Color(0xFF331B13)
                            isSelected -> Color(0xFFFFF2EB)
                            isDark -> Color(0xFF242426)
                            else -> Color(0xFFF4F6F9)
                        },
                        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                        label = "callout_bg_${spot.categoryCode}",
                    )
                    val border by animateColorAsState(
                        targetValue = if (isSelected) palette.activePinStart.copy(alpha = 0.78f) else Color.Transparent,
                        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                        label = "callout_border_${spot.categoryCode}",
                    )

                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = bg,
                        border = if (isSelected) BorderStroke(1.2.dp, border) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                            }
                            .clip(RoundedCornerShape(13.dp))
                            .semantics { selected = isSelected }
                            .clickable(role = Role.Checkbox) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleCategory(spot.categoryCode)
                            },
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(spot.titleRes),
                                style = ScrenaTheme.textScale.caption1.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (isSelected) {
                                    if (isDark) Color(0xFFFB923C) else Color(0xFFC2410C)
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(spot.descRes),
                                style = ScrenaTheme.textScale.caption2.copy(
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Normal,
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
            style = ScrenaTheme.textScale.caption2.copy(lineHeight = 16.sp),
            color = ScrenaTheme.colors.textTertiary,
        )
    }
}

@Composable
private fun AbdomenMap3DCard(
    selected: PainLocationOption?,
    onSelect: (PainLocationOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val palette = body3DPalette(isDark)
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val pulse = rememberAnatomy3DPulse(reducedMotion)
    val diagramCd = stringResource(R.string.screening_pain_diagram_cd)

    val studioBg = Brush.radialGradient(colors = listOf(palette.studioBgTop, palette.studioBgBottom))
    val zoneOptions = listOf(
        PainLocationOption.EPIGASTRIC,
        PainLocationOption.UMBILICAL,
        PainLocationOption.RLQ,
        PainLocationOption.LLQ,
    )
    val zoneScales = zoneOptions.associateWith { opt ->
        val active = selected == opt || selected == PainLocationOption.DIFFUSE
        val scale by animateFloatAsState(
            targetValue = if (active) 1.18f else 1.0f,
            animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
            label = "abdomen_pin_scale_${opt.name}",
        )
        scale
    }

    ScrenaCard(
        modifier = modifier,
        contentPadding = ScrenaTheme.spacing.md,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.22f)
                .clip(RoundedCornerShape(ScrenaTheme.radius.sm))
                .background(studioBg)
                .border(
                    width = 1.dp,
                    color = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE2E8F0),
                    shape = RoundedCornerShape(ScrenaTheme.radius.sm),
                )
                .semantics { contentDescription = diagramCd }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val x = offset.x / size.width.coerceAtLeast(1)
                        val y = offset.y / size.height.coerceAtLeast(1)
                        val hit = when {
                            y < 0.36f && x in 0.28f..0.72f -> PainLocationOption.EPIGASTRIC
                            y in 0.36f..0.58f && x in 0.34f..0.66f -> PainLocationOption.UMBILICAL
                            // Sisi kanan pasien = sisi kiri layar pada tampilan anatomi depan
                            y >= 0.56f && x < 0.49f -> PainLocationOption.RLQ
                            y >= 0.56f && x > 0.51f -> PainLocationOption.LLQ
                            else -> PainLocationOption.DIFFUSE
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(hit)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawClinicalStudioGrid(palette)
                drawSculpted3DAbdomen(palette)

                val w = size.width
                val h = size.height
                val cx = w / 2f

                // Aura menyebar halus untuk opsi "Menyebar / seluruh perut"
                if (selected == PainLocationOption.DIFFUSE) {
                    val glowRadius = w * (0.27f + 0.03f * pulse)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.activePinStart.copy(alpha = 0.38f),
                                palette.activePinEnd.copy(alpha = 0.16f),
                                Color.Transparent,
                            ),
                            center = Offset(cx, h * 0.52f),
                            radius = glowRadius,
                        ),
                        radius = glowRadius,
                        center = Offset(cx, h * 0.52f),
                    )
                }

                val zones = listOf(
                    PainLocationOption.EPIGASTRIC to Offset(cx, h * 0.26f),
                    PainLocationOption.UMBILICAL to Offset(cx, h * 0.49f),
                    PainLocationOption.RLQ to Offset(cx - w * 0.125f, h * 0.71f),
                    PainLocationOption.LLQ to Offset(cx + w * 0.125f, h * 0.71f),
                )

                // Garis penunjuk callout halus menuju pill status saat satu titik spesifik dipilih
                if (selected != null && selected != PainLocationOption.DIFFUSE) {
                    val activePos = zones.firstOrNull { it.first == selected }?.second
                    if (activePos != null) {
                        val anchor = Offset(cx, h * 0.87f)
                        drawLine(
                            color = palette.activePinStart.copy(alpha = 0.65f),
                            start = activePos,
                            end = anchor,
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f),
                        )
                    }
                }

                zones.forEach { (opt, pos) ->
                    val active = selected == opt || selected == PainLocationOption.DIFFUSE
                    drawPulsing3DHotspot(
                        center = pos,
                        active = active,
                        pulse = pulse,
                        scaleFactor = zoneScales[opt] ?: 1f,
                        palette = palette,
                    )
                }
            }

            // Kapsul Apple Liquid Glass "Kanan" & "Kiri" + badge area terpilih
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiquidGlassOrientationPill(
                    text = stringResource(R.string.screening_pain_side_right_short),
                    isDark = isDark,
                )
                selected?.let { activeLoc ->
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFF97316).copy(alpha = if (isDark) 0.28f else 0.16f),
                        border = BorderStroke(1.dp, Color(0xFFF97316).copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = activeLoc.label,
                            style = ScrenaTheme.textScale.caption2.copy(
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                LiquidGlassOrientationPill(
                    text = stringResource(R.string.screening_pain_side_left_short),
                    isDark = isDark,
                )
            }
        }
    }
}

@Composable
private fun ReadonlyAnatomySummary3DCard(
    selectedCategories: Set<String>,
    selectedPainLocation: PainLocationOption?,
    title: String?,
    subtitle: String?,
    badge: String?,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val palette = body3DPalette(isDark)
    val reducedMotion = rememberReducedMotion()
    val pulse = rememberAnatomy3DPulse(reducedMotion)
    val studioBg = Brush.radialGradient(colors = listOf(palette.studioBgTop, palette.studioBgBottom))
    val showFocusedAbdomen = selectedPainLocation != null
    val cardTitle = title ?: stringResource(R.string.anatomy_summary_default_title)

    ScrenaCard(
        modifier = modifier,
        contentPadding = ScrenaTheme.spacing.md,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Mini viewport 3D seragam (kiri)
            Box(
                modifier = Modifier
                    .size(width = 122.dp, height = 140.dp)
                    .clip(RoundedCornerShape(ScrenaTheme.radius.sm))
                    .background(studioBg)
                    .border(
                        width = 1.dp,
                        color = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE2E8F0),
                        shape = RoundedCornerShape(ScrenaTheme.radius.sm),
                    ),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawClinicalStudioGrid(palette)
                    if (showFocusedAbdomen) {
                        drawSculpted3DAbdomen(palette)
                        val w = size.width
                        val h = size.height
                        val cx = w / 2f
                        if (selectedPainLocation == PainLocationOption.DIFFUSE) {
                            val glowRadius = w * (0.28f + 0.03f * pulse)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        palette.activePinStart.copy(alpha = 0.40f),
                                        palette.activePinEnd.copy(alpha = 0.16f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(cx, h * 0.52f),
                                    radius = glowRadius,
                                ),
                                radius = glowRadius,
                                center = Offset(cx, h * 0.52f),
                            )
                        }
                        val zones = listOf(
                            PainLocationOption.EPIGASTRIC to Offset(cx, h * 0.26f),
                            PainLocationOption.UMBILICAL to Offset(cx, h * 0.49f),
                            PainLocationOption.RLQ to Offset(cx - w * 0.13f, h * 0.71f),
                            PainLocationOption.LLQ to Offset(cx + w * 0.13f, h * 0.71f),
                        )
                        zones.forEach { (opt, pos) ->
                            val active = selectedPainLocation == opt || selectedPainLocation == PainLocationOption.DIFFUSE
                            drawPulsing3DHotspot(
                                center = pos,
                                active = active,
                                pulse = pulse,
                                scaleFactor = if (active) 1.05f else 0.72f,
                                palette = palette,
                            )
                        }
                    } else {
                        drawSculpted3DTorso(palette)
                        BODY_3D_TORSO_HOTSPOTS.forEach { spot ->
                            val active = spot.categoryCode in selectedCategories
                            val pinCenter = Offset(size.width * spot.xFrac, size.height * spot.yFrac)
                            drawPulsing3DHotspot(
                                center = pinCenter,
                                active = active,
                                pulse = pulse,
                                scaleFactor = if (active) 1.05f else 0.68f,
                                palette = palette,
                            )
                        }
                    }
                }

                // Kapsul Kanan / Kiri ringkas
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 5.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    LiquidGlassOrientationPill(
                        text = stringResource(R.string.screening_pain_side_right_short),
                        isDark = isDark,
                        compact = true,
                    )
                    LiquidGlassOrientationPill(
                        text = stringResource(R.string.screening_pain_side_left_short),
                        isDark = isDark,
                        compact = true,
                    )
                }
            }

            // Ringkasan klinis area anatomi (kanan)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = cardTitle,
                    style = ScrenaTheme.textScale.headline.copy(
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFF97316).copy(alpha = if (isDark) 0.24f else 0.14f),
                        border = BorderStroke(1.dp, Color(0xFFF97316).copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = badge,
                            style = ScrenaTheme.textScale.caption2.copy(
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = ScrenaTheme.textScale.footnote.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassOrientationPill(
    text: String,
    isDark: Boolean,
    compact: Boolean = false,
) {
    Surface(
        shape = CircleShape,
        color = if (isDark) Color(0xFF1E293B).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.80f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.75f),
        ),
        shadowElevation = if (isDark) 0.dp else 1.dp,
    ) {
        Text(
            text = text,
            style = ScrenaTheme.textScale.caption2.copy(
                fontSize = if (compact) 9.5.sp else 11.sp,
                lineHeight = if (compact) 13.sp else 15.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155),
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 10.dp,
                vertical = if (compact) 2.dp else 4.dp,
            ),
        )
    }
}

@Composable
private fun rememberAnatomy3DPulse(reducedMotion: Boolean): Float {
    if (reducedMotion) return 0.5f
    val transition = rememberInfiniteTransition(label = "interactive_body_3d_pulse")
    val value by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_wave",
    )
    return value
}

/** Grid studio klinis halus untuk kedalaman perspektif 3D. */
private fun DrawScope.drawClinicalStudioGrid(palette: Body3DPalette) {
    val step = 22.dp.toPx()
    var x = step
    while (x < size.width) {
        drawLine(palette.gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.75f)
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(palette.gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.75f)
        y += step
    }
}

/**
 * Menggambar anatomi torso 3D matte/translucent bervolume:
 * - Gradasi biru-perak berdimensi (#E2E8F0 -> #CBD5E1 Light / #334155 -> #1E293B Dark).
 * - Specular highlight 3D (#F8FAFC Light / #475569 Dark) dari arah studio kiri-atas.
 * - Garis tepi presisi (#94A3B8 Light / #64748B Dark) + landmark selangka, tulang dada, rusuk, pusar, dan pinggul.
 */
private fun DrawScope.drawSculpted3DTorso(palette: Body3DPalette) {
    val w = size.width
    val h = size.height
    val cx = w * 0.49f

    val torsoPath = Path().apply {
        moveTo(cx - w * 0.11f, h * 0.05f)
        cubicTo(cx - w * 0.12f, h * 0.13f, cx - w * 0.25f, h * 0.15f, cx - w * 0.35f, h * 0.21f)
        cubicTo(cx - w * 0.40f, h * 0.25f, cx - w * 0.41f, h * 0.36f, cx - w * 0.36f, h * 0.47f)
        lineTo(cx - w * 0.27f, h * 0.46f)
        cubicTo(cx - w * 0.25f, h * 0.56f, cx - w * 0.22f, h * 0.65f, cx - w * 0.26f, h * 0.78f)
        cubicTo(cx - w * 0.28f, h * 0.86f, cx - w * 0.25f, h * 0.93f, cx - w * 0.16f, h * 0.95f)
        lineTo(cx + w * 0.16f, h * 0.95f)
        cubicTo(cx + w * 0.25f, h * 0.93f, cx + w * 0.28f, h * 0.86f, cx + w * 0.26f, h * 0.78f)
        cubicTo(cx + w * 0.22f, h * 0.65f, cx + w * 0.25f, h * 0.56f, cx + w * 0.27f, h * 0.46f)
        lineTo(cx + w * 0.36f, h * 0.47f)
        cubicTo(cx + w * 0.41f, h * 0.36f, cx + w * 0.40f, h * 0.25f, cx + w * 0.35f, h * 0.21f)
        cubicTo(cx + w * 0.25f, h * 0.15f, cx + w * 0.12f, h * 0.13f, cx + w * 0.11f, h * 0.05f)
        close()
    }

    // 1. Bayangan dasar 3D di bawah torso
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(palette.floorShadow, Color.Transparent),
            center = Offset(cx, h * 0.95f),
            radius = w * 0.34f,
        ),
        topLeft = Offset(cx - w * 0.32f, h * 0.91f),
        size = Size(w * 0.64f, h * 0.08f),
    )

    // 2. Pencahayaan silindris 3D utama
    val bodyBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0.0f to palette.shadowEdge,
            0.28f to palette.specularHighlight,
            0.54f to palette.baseFill,
            0.84f to palette.shadowEdge,
            1.0f to palette.rimLight,
        ),
        startX = cx - w * 0.39f,
        endX = cx + w * 0.39f,
    )
    drawPath(torsoPath, brush = bodyBrush)

    // 3. Volume specular 3D pada area dada & perut atas (lampu studio kiri-atas)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(palette.specularHighlight.copy(alpha = 0.72f), Color.Transparent),
            center = Offset(cx - w * 0.07f, h * 0.30f),
            radius = w * 0.24f,
        ),
        topLeft = Offset(cx - w * 0.26f, h * 0.16f),
        size = Size(w * 0.42f, h * 0.28f),
    )

    // 4. Kontur bayangan otot/rusuk bawah 3D (memberi dimensi cekung di bawah lengkung rusuk)
    val ribShadowPath = Path().apply {
        moveTo(cx - w * 0.22f, h * 0.44f)
        quadraticTo(cx - w * 0.11f, h * 0.34f, cx, h * 0.36f)
        quadraticTo(cx + w * 0.11f, h * 0.34f, cx + w * 0.22f, h * 0.44f)
        quadraticTo(cx + w * 0.12f, h * 0.41f, cx, h * 0.42f)
        quadraticTo(cx - w * 0.12f, h * 0.41f, cx - w * 0.22f, h * 0.44f)
        close()
    }
    drawPath(ribShadowPath, color = palette.shadowEdge.copy(alpha = 0.55f))

    // 5. Outline presisi 3D (#94A3B8 Light / #64748B Dark)
    drawPath(
        path = torsoPath,
        color = palette.outlineColor,
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // 6. Landmark anatomis tegas (selangka, sternum, lengkung rusuk, linea alba, pusar, panggul)
    val landmarkStroke = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round)
    val highlightStroke = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round)

    // Tulang selangka (clavicles) + cekung leher
    val clavicles = Path().apply {
        moveTo(cx - w * 0.04f, h * 0.18f)
        quadraticTo(cx - w * 0.15f, h * 0.155f, cx - w * 0.26f, h * 0.205f)
        moveTo(cx + w * 0.04f, h * 0.18f)
        quadraticTo(cx + w * 0.15f, h * 0.155f, cx + w * 0.26f, h * 0.205f)
    }
    drawPath(clavicles, color = palette.landmarkLine, style = landmarkStroke)

    // Garis dada (pectoralis / sternum)
    val sternum = Path().apply {
        moveTo(cx - w * 0.21f, h * 0.31f)
        quadraticTo(cx - w * 0.10f, h * 0.35f, cx - w * 0.02f, h * 0.32f)
        moveTo(cx + w * 0.21f, h * 0.31f)
        quadraticTo(cx + w * 0.10f, h * 0.35f, cx + w * 0.02f, h * 0.32f)
    }
    drawPath(sternum, color = palette.landmarkLine.copy(alpha = 0.52f), style = highlightStroke)

    // Lengkung tulang rusuk bawah (batas ulu hati)
    val ribArch = Path().apply {
        moveTo(cx - w * 0.22f, h * 0.45f)
        quadraticTo(cx - w * 0.11f, h * 0.34f, cx, h * 0.36f)
        quadraticTo(cx + w * 0.11f, h * 0.34f, cx + w * 0.22f, h * 0.45f)
    }
    drawPath(ribArch, color = palette.landmarkLine, style = landmarkStroke)

    // Garis tengah halus (linea alba) + lekuk pusar 3D ber-bevel
    drawLine(
        color = palette.landmarkLine.copy(alpha = 0.48f),
        start = Offset(cx, h * 0.37f),
        end = Offset(cx, h * 0.70f),
        strokeWidth = 1.dp.toPx(),
    )
    drawCircle(
        color = palette.landmarkHighlight,
        radius = 3.2.dp.toPx(),
        center = Offset(cx + 0.6.dp.toPx(), h * 0.63f + 0.6.dp.toPx()),
        style = Stroke(width = 1.dp.toPx()),
    )
    drawCircle(
        color = palette.landmarkLine,
        radius = 2.8.dp.toPx(),
        center = Offset(cx, h * 0.63f),
        style = Stroke(width = 1.15.dp.toPx()),
    )

    // Lengkung panggul (iliac crest)
    val pelvisArch = Path().apply {
        moveTo(cx - w * 0.23f, h * 0.78f)
        quadraticTo(cx, h * 0.91f, cx + w * 0.23f, h * 0.78f)
    }
    drawPath(pelvisArch, color = palette.landmarkLine, style = landmarkStroke)
}

/**
 * Menggambar peta abdomen 3D terfokus (rusuk bawah, ulu hati, kuadran, pusar, dan pinggul)
 * dengan kontras tegas dan volume pencahayaan studio.
 */
private fun DrawScope.drawSculpted3DAbdomen(palette: Body3DPalette) {
    val w = size.width
    val h = size.height
    val cx = w / 2f

    val abdomenPath = Path().apply {
        moveTo(cx - w * 0.30f, h * 0.06f)
        lineTo(cx + w * 0.30f, h * 0.06f)
        cubicTo(cx + w * 0.29f, h * 0.27f, cx + w * 0.23f, h * 0.46f, cx + w * 0.27f, h * 0.68f)
        cubicTo(cx + w * 0.29f, h * 0.80f, cx + w * 0.26f, h * 0.90f, cx + w * 0.19f, h * 0.94f)
        lineTo(cx - w * 0.19f, h * 0.94f)
        cubicTo(cx - w * 0.26f, h * 0.90f, cx - w * 0.29f, h * 0.80f, cx - w * 0.27f, h * 0.68f)
        cubicTo(cx - w * 0.23f, h * 0.46f, cx - w * 0.29f, h * 0.27f, cx - w * 0.30f, h * 0.06f)
        close()
    }

    // 1. Pencahayaan silindris 3D utama
    val bodyBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0.0f to palette.shadowEdge,
            0.28f to palette.specularHighlight,
            0.55f to palette.baseFill,
            0.85f to palette.shadowEdge,
            1.0f to palette.rimLight,
        ),
        startX = cx - w * 0.31f,
        endX = cx + w * 0.31f,
    )
    drawPath(abdomenPath, brush = bodyBrush)

    // 2. Specular highlight 3D di tengah-atas perut
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(palette.specularHighlight.copy(alpha = 0.68f), Color.Transparent),
            center = Offset(cx - w * 0.06f, h * 0.36f),
            radius = w * 0.22f,
        ),
        topLeft = Offset(cx - w * 0.22f, h * 0.20f),
        size = Size(w * 0.36f, h * 0.34f),
    )

    // 3. Outline presisi 3D (#94A3B8 Light / #64748B Dark)
    drawPath(
        path = abdomenPath,
        color = palette.outlineColor,
        style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // 4. Lengkung tulang rusuk bawah (epigastrium), garis kuadran, pusar 3D, & lengkung panggul
    val ribStroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
    val ribArch = Path().apply {
        moveTo(cx - w * 0.25f, h * 0.29f)
        quadraticTo(cx - w * 0.12f, h * 0.14f, cx, h * 0.165f)
        quadraticTo(cx + w * 0.12f, h * 0.14f, cx + w * 0.25f, h * 0.29f)
    }
    drawPath(ribArch, color = palette.landmarkLine, style = ribStroke)

    val ribArchUpper = Path().apply {
        moveTo(cx - w * 0.26f, h * 0.20f)
        quadraticTo(cx - w * 0.13f, h * 0.095f, cx, h * 0.11f)
        quadraticTo(cx + w * 0.13f, h * 0.095f, cx + w * 0.26f, h * 0.20f)
    }
    drawPath(ribArchUpper, color = palette.landmarkLine.copy(alpha = 0.52f), style = Stroke(width = 1.05.dp.toPx()))

    // Garis panduan kuadran (Kanan/Kiri & Atas/Bawah)
    val quadDash = PathEffect.dashPathEffect(floatArrayOf(5f, 7f), 0f)
    drawLine(
        color = palette.landmarkLine.copy(alpha = 0.55f),
        start = Offset(cx, h * 0.18f),
        end = Offset(cx, h * 0.84f),
        strokeWidth = 0.95.dp.toPx(),
        pathEffect = quadDash,
    )
    drawLine(
        color = palette.landmarkLine.copy(alpha = 0.55f),
        start = Offset(cx - w * 0.23f, h * 0.49f),
        end = Offset(cx + w * 0.23f, h * 0.49f),
        strokeWidth = 0.95.dp.toPx(),
        pathEffect = quadDash,
    )

    // Lekuk pusar 3D
    drawCircle(
        color = palette.landmarkHighlight,
        radius = 4.2.dp.toPx(),
        center = Offset(cx + 0.7.dp.toPx(), h * 0.49f + 0.7.dp.toPx()),
        style = Stroke(width = 1.dp.toPx()),
    )
    drawCircle(
        color = palette.landmarkLine,
        radius = 3.8.dp.toPx(),
        center = Offset(cx, h * 0.49f),
        style = Stroke(width = 1.3.dp.toPx()),
    )

    // Lengkung panggul (iliac crest)
    val pelvis = Path().apply {
        moveTo(cx - w * 0.25f, h * 0.72f)
        quadraticTo(cx, h * 0.91f, cx + w * 0.25f, h * 0.72f)
    }
    drawPath(pelvis, color = palette.landmarkLine, style = ribStroke)
}

/**
 * Pin hotspot 3D berlapis dengan pulsing ring biru langit (#0EA5E9) saat netral,
 * dan merah-oranye klinis (#F97316 -> #EF4444) dengan glow halus saat aktif / terpilih.
 */
private fun DrawScope.drawPulsing3DHotspot(
    center: Offset,
    active: Boolean,
    pulse: Float,
    scaleFactor: Float,
    palette: Body3DPalette,
) {
    val baseColor = if (active) palette.activePinStart else palette.neutralPin
    val coreColor = if (active) palette.activePinEnd else palette.neutralPin

    // 1. Cincin denyut mengembang halus (soft pulsing ring)
    val maxRing = (if (active) 25.dp.toPx() else 16.dp.toPx()) * scaleFactor
    val minRing = (if (active) 10.dp.toPx() else 7.dp.toPx()) * scaleFactor
    val ringRadius = minRing + (maxRing - minRing) * pulse
    val ringAlpha = (1f - pulse) * (if (active) 0.58f else 0.36f)
    drawCircle(
        color = baseColor.copy(alpha = ringAlpha),
        radius = ringRadius,
        center = center,
    )

    // 2. Pendaran cahaya radial (glow) di permukaan anatomi
    val glowRadius = (if (active) 20.dp.toPx() else 12.dp.toPx()) * scaleFactor
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                baseColor.copy(alpha = if (active) 0.46f else 0.22f),
                coreColor.copy(alpha = if (active) 0.16f else 0.05f),
                Color.Transparent,
            ),
            center = center,
            radius = glowRadius,
        ),
        radius = glowRadius,
        center = center,
    )

    // 3. Cincin kaca putih (collar) + inti 3D dengan specular highlight
    val collarR = (if (active) 8.4.dp.toPx() else 6.4.dp.toPx()) * scaleFactor
    val coreR = (if (active) 5.4.dp.toPx() else 3.9.dp.toPx()) * scaleFactor
    drawCircle(color = Color.White.copy(alpha = 0.96f), radius = collarR, center = center)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(baseColor, coreColor),
            center = Offset(center.x - coreR * 0.25f, center.y - coreR * 0.25f),
            radius = coreR * 1.3f,
        ),
        radius = coreR,
        center = center,
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = coreR * 0.34f,
        center = Offset(center.x - coreR * 0.26f, center.y - coreR * 0.26f),
    )
}
