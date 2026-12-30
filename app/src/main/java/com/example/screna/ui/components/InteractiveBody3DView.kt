package com.example.screna.ui.components

import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded._360
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.screna.R
import com.example.screna.domain.engine.PainLocationOption
import com.example.screna.domain.engine.ScreeningPathwayCatalog
import com.example.screna.ui.theme.ScrenaTheme
import com.example.screna.ui.theme.rememberReducedMotion
import kotlin.math.hypot

/**
 * Mode tampilan terpusat untuk [InteractiveBody3DView] agar seluruh layar anatomi Screna
 * memakai model 3D tubuh manusia asli (Three.js WebGL2 + human_body.glb 100% offline).
 */
enum class Body3DViewMode {
    /** Langkah 1/4: Torso depan 3D penuh dengan 4 hotspot keluhan utama & zoom interaktif. */
    TORSO_OVERVIEW,

    /** Langkah 3/4: Peta abdomen 3D terfokus dengan 5 zona nyeri interaktif & kapsul Kanan/Kiri. */
    ABDOMEN_MAP,

    /** Halaman Hasil (S5/S6), Detail Riwayat (S7), dan Detail Edukasi: ringkasan anatomi 3D interaktif putar. */
    READONLY_SUMMARY,
}

/**
 * Spesifikasi hotspot torso 3D (tetap dipertahankan untuk kompatibilitas unit test & label).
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
 * Komponen terpusat visualisasi anatomi 3D tubuh manusia asli (kulit natural, putar 360 derajat,
 * zoom otomatis ke area aktif) dengan gaya Apple Liquid Glass.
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
    onColoredCanvas: Boolean = false,
) {
    when (mode) {
        Body3DViewMode.TORSO_OVERVIEW -> TorsoOverview3DCard(
            selectedCategories = selectedCategories,
            onToggleCategory = onToggleCategory ?: {},
            onColoredCanvas = onColoredCanvas,
            modifier = modifier,
        )
        Body3DViewMode.ABDOMEN_MAP -> AbdomenMap3DCard(
            selected = selectedPainLocation,
            onSelect = onSelectPainLocation ?: {},
            onColoredCanvas = onColoredCanvas,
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

@Composable
private fun TorsoOverview3DCard(
    selectedCategories: Set<String>,
    onToggleCategory: (String) -> Unit,
    onColoredCanvas: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val haptic = LocalHapticFeedback.current
    val anatomyCd = stringResource(R.string.screening_anatomy_cd)
    var resetSignal by remember { mutableIntStateOf(0) }
    val activeHotspot = BODY_3D_TORSO_HOTSPOTS.firstOrNull { it.categoryCode in selectedCategories }
    val activeLabel = activeHotspot?.let { stringResource(it.titleRes) }

    val cardContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(330.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        width = 1.dp,
                        color = if (onColoredCanvas) Color.White.copy(alpha = 0.24f) else ScrenaTheme.colors.hairline,
                        shape = RoundedCornerShape(20.dp),
                    )
                    .semantics { contentDescription = anatomyCd },
            ) {
                Body3DWebViewCanvas(
                    mode = Body3DViewMode.TORSO_OVERVIEW,
                    selectedCategories = selectedCategories,
                    selectedPain = null,
                    isDark = isDark,
                    onColoredCanvas = onColoredCanvas,
                    compact = false,
                    resetSignal = resetSignal,
                    onSelectCategory = { code ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleCategory(code)
                    },
                    onSelectPain = {},
                    modifier = Modifier.fillMaxSize(),
                )

                // Overlay atas: hint putar 360 derajat & tombol Reset kamera
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LiquidGlassStagePill(
                        text = "360° - Putar & Ketuk",
                        icon = Icons.AutoMirrored.Rounded._360,
                        darkGlass = onColoredCanvas || isDark,
                    )
                    LiquidGlassStagePill(
                        text = "Reset",
                        icon = Icons.Rounded.Refresh,
                        darkGlass = onColoredCanvas || isDark,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            resetSignal++
                        },
                    )
                }

                // Overlay bawah: orientasi Kanan / area aktif / Kiri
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
                        isDark = onColoredCanvas || isDark,
                    )
                    if (!activeLabel.isNullOrBlank()) {
                        LiquidGlassActiveSelectionPill(text = activeLabel)
                    }
                    LiquidGlassOrientationPill(
                        text = stringResource(R.string.screening_pain_side_left_short),
                        isDark = onColoredCanvas || isDark,
                    )
                }
            }

            // Grid 2x2 pill wilayah ringkas yang tersinkronisasi dua arah dengan zoom 3D
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BODY_3D_TORSO_HOTSPOTS.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { spot ->
                            val isSelected = spot.categoryCode in selectedCategories
                            QuickRegionChip(
                                title = stringResource(spot.titleRes),
                                selected = isSelected,
                                onColoredCanvas = onColoredCanvas,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleCategory(spot.categoryCode)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }

            Text(
                text = "Seret tubuh untuk memutar 360 derajat, cubit untuk zoom, atau ketuk area keluhan pada kulit.",
                style = ScrenaTheme.textScale.caption2.copy(lineHeight = 16.sp),
                color = if (onColoredCanvas) Color.White.copy(alpha = 0.78f) else ScrenaTheme.colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (onColoredCanvas) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        ) {
            Box(modifier = Modifier.padding(14.dp)) { cardContent() }
        }
    } else {
        ScrenaCard(
            modifier = modifier,
            contentPadding = ScrenaTheme.spacing.md,
        ) { cardContent() }
    }
}

@Composable
private fun AbdomenMap3DCard(
    selected: PainLocationOption?,
    onSelect: (PainLocationOption) -> Unit,
    onColoredCanvas: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = ScrenaTheme.colors.isDark
    val haptic = LocalHapticFeedback.current
    val diagramCd = stringResource(R.string.screening_pain_diagram_cd)
    var resetSignal by remember { mutableIntStateOf(0) }

    val innerContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(315.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(
                    width = 1.dp,
                    color = if (onColoredCanvas) Color.White.copy(alpha = 0.24f) else ScrenaTheme.colors.hairline,
                    shape = RoundedCornerShape(20.dp),
                )
                .semantics { contentDescription = diagramCd },
        ) {
            Body3DWebViewCanvas(
                mode = Body3DViewMode.ABDOMEN_MAP,
                selectedCategories = emptySet(),
                selectedPain = selected?.name,
                isDark = isDark,
                onColoredCanvas = onColoredCanvas,
                compact = false,
                resetSignal = resetSignal,
                onSelectCategory = {},
                onSelectPain = { painName ->
                    PainLocationOption.entries.firstOrNull { it.name == painName }?.let { loc ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(loc)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            // Overlay atas: hint 360° & Reset kamera
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiquidGlassStagePill(
                    text = "360° - Putar & Ketuk",
                    icon = Icons.AutoMirrored.Rounded._360,
                    darkGlass = onColoredCanvas || isDark,
                )
                LiquidGlassStagePill(
                    text = "Reset",
                    icon = Icons.Rounded.Refresh,
                    darkGlass = onColoredCanvas || isDark,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        resetSignal++
                    },
                )
            }

            // Overlay bawah: Kanan, label nyeri terpilih, Kiri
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
                    isDark = onColoredCanvas || isDark,
                )
                selected?.let { activeLoc ->
                    LiquidGlassActiveSelectionPill(text = activeLoc.label)
                }
                LiquidGlassOrientationPill(
                    text = stringResource(R.string.screening_pain_side_left_short),
                    isDark = onColoredCanvas || isDark,
                )
            }
        }
    }

    if (onColoredCanvas) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        ) {
            Box(modifier = Modifier.padding(12.dp)) { innerContent() }
        }
    } else {
        ScrenaCard(
            modifier = modifier,
            contentPadding = ScrenaTheme.spacing.sm,
        ) { innerContent() }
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
            Box(
                modifier = Modifier
                    .size(width = 142.dp, height = 176.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(
                        width = 1.dp,
                        color = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE2E8F0),
                        shape = RoundedCornerShape(16.dp),
                    ),
            ) {
                Body3DWebViewCanvas(
                    mode = Body3DViewMode.READONLY_SUMMARY,
                    selectedCategories = selectedCategories,
                    selectedPain = selectedPainLocation?.name,
                    isDark = isDark,
                    onColoredCanvas = false,
                    compact = true,
                    resetSignal = 0,
                    onSelectCategory = {},
                    onSelectPain = {},
                    modifier = Modifier.fillMaxSize(),
                )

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

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = cardTitle,
                    style = ScrenaTheme.textScale.headline.copy(
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFF97316).copy(alpha = if (isDark) 0.22f else 0.14f),
                        border = BorderStroke(0.8.dp, Color(0xFFF97316).copy(alpha = 0.42f)),
                    ) {
                        Text(
                            text = badge,
                            style = ScrenaTheme.textScale.caption2.copy(
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = ScrenaTheme.textScale.caption1.copy(
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickRegionChip(
    title: String,
    selected: Boolean,
    onColoredCanvas: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    val isDark = ScrenaTheme.colors.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "region_chip_scale",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            selected && onColoredCanvas -> Color.White
            selected -> Color(0xFFFFF2EB)
            onColoredCanvas -> Color.White.copy(alpha = 0.16f)
            isDark -> Color(0xFF242B35)
            else -> Color(0xFFF4F6F9)
        },
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "region_chip_bg",
    )
    val fgColor by animateColorAsState(
        targetValue = when {
            selected && onColoredCanvas -> Color(0xFFC2410C)
            selected -> if (isDark) Color(0xFFFB923C) else Color(0xFFC2410C)
            onColoredCanvas -> Color.White
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "region_chip_fg",
    )
    val borderColor = when {
        selected -> Color(0xFFF97316).copy(alpha = if (onColoredCanvas) 0.90f else 0.72f)
        onColoredCanvas -> Color.White.copy(alpha = 0.30f)
        else -> ScrenaTheme.colors.hairline
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(width = if (selected) 1.4.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(14.dp))
            .semantics { this.selected = selected }
            .clickable(
                role = Role.RadioButton,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Text(
            text = title,
            style = ScrenaTheme.textScale.caption1.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LiquidGlassStagePill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    darkGlass: Boolean,
    onClick: (() -> Unit)? = null,
) {
    val bg = if (darkGlass) Color(0xFF0F172A).copy(alpha = 0.56f) else Color.White.copy(alpha = 0.80f)
    val border = if (darkGlass) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.92f)
    val fg = if (darkGlass) Color.White else Color(0xFF0F172A)

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            role = Role.Button,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(0.8.dp, border, CircleShape)
            .then(clickMod)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = text,
            style = ScrenaTheme.textScale.caption2.copy(
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
private fun LiquidGlassActiveSelectionPill(text: String) {
    Surface(
        shape = CircleShape,
        color = Color(0xFFEA580C).copy(alpha = 0.90f),
        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.55f)),
    ) {
        Text(
            text = text,
            style = ScrenaTheme.textScale.caption2.copy(
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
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
        color = if (isDark) Color(0xFF0F172A).copy(alpha = 0.56f) else Color.White.copy(alpha = 0.80f),
        border = BorderStroke(
            width = 0.8.dp,
            color = if (isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.92f),
        ),
    ) {
        Text(
            text = text,
            style = ScrenaTheme.textScale.caption2.copy(
                fontSize = if (compact) 9.5.sp else 10.5.sp,
                lineHeight = if (compact) 13.sp else 14.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = if (isDark) Color.White else Color(0xFF334155),
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 2.dp else 4.dp,
            ),
        )
    }
}
