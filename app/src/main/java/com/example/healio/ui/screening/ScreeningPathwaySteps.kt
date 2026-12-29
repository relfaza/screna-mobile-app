package com.example.healio.ui.screening

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.healio.R
import com.example.healio.domain.complaintLabel
import com.example.healio.domain.engine.PainLocationOption
import com.example.healio.domain.engine.ScreeningPathwayCatalog
import com.example.healio.ui.components.Body3DViewMode
import com.example.healio.ui.components.InteractiveBody3DView
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaPrimaryButton
import com.example.healio.ui.components.ScrenaSecondaryButton
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion

/**
 * Pertanyaan pembuka pengarah khusus Jalur D ("Tunjuk lokasi nyeri" pada peta anatomi abdomen 3D).
 * Di K13, Jalur A tidak lagi memiliki pembuka redundan.
 */
@Composable
fun PathwayOpenerStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    if (state.activeCategory == ScreeningPathwayCatalog.CAT_ABDOMINAL) {
        AbdominalPainLocationStep(state, vm)
    } else {
        ScrenaPrimaryButton(
            text = stringResource(R.string.action_continue),
            pill = true,
            onClick = { vm.onEvent(ScreeningEvent.ConfirmPathwayOpener) },
        )
    }
}

@Composable
private fun AbdominalPainLocationStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
        Text(
            text = stringResource(R.string.screening_opener_pain_title),
            style = ScrenaTheme.textScale.title1,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.screening_opener_pain_subtitle),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    // Peta anatomi abdomen 3D terpusat dengan pin berdenyut & kapsul Liquid Glass Kanan/Kiri
    InteractiveBody3DView(
        mode = Body3DViewMode.ABDOMEN_MAP,
        selectedPainLocation = state.painLocation,
        onSelectPainLocation = { vm.onEvent(ScreeningEvent.SelectPainLocation(it)) },
    )

    // Grid lokasi nyeri simetris (2 kolom untuk 4 kuadran + 1 baris penuh untuk "Menyebar / seluruh perut")
    val gridLocations = remember { PainLocationOption.entries.filter { it != PainLocationOption.DIFFUSE } }
    ScrenaCard(contentPadding = ScrenaTheme.spacing.md) {
        Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
            gridLocations.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                ) {
                    pair.forEach { loc ->
                        PainLocationGridChip(
                            label = loc.label,
                            selected = state.painLocation == loc,
                            onClick = { vm.onEvent(ScreeningEvent.SelectPainLocation(loc)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            PainLocationGridChip(
                label = PainLocationOption.DIFFUSE.label,
                selected = state.painLocation == PainLocationOption.DIFFUSE,
                onClick = { vm.onEvent(ScreeningEvent.SelectPainLocation(PainLocationOption.DIFFUSE)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        state.painLocation?.let { loc ->
            Text(
                text = "${loc.label}: ${loc.hint}",
                style = ScrenaTheme.textScale.caption1.copy(lineHeight = 18.sp),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }

    Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

    // Satu tombol aksi utama berbentuk pill penuh ala iOS
    ScrenaPrimaryButton(
        text = stringResource(R.string.screening_opener_next_btn),
        enabled = state.painLocation != null,
        pill = true,
        onClick = { vm.onEvent(ScreeningEvent.ConfirmPathwayOpener) },
    )
}

@Composable
private fun PainLocationGridChip(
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
        targetValue = if (pressed && !reducedMotion) ScrenaTheme.motion.pressScale else 1f,
        animationSpec = ScrenaTheme.motion.pressSpring(reducedMotion),
        label = "pain_chip_scale",
    )
    val activeAccent = Color(0xFFF97316)
    val bg by animateColorAsState(
        targetValue = when {
            selected && isDark -> Color(0xFF331B13)
            selected -> Color(0xFFFFF2EB)
            else -> ScrenaTheme.colors.surfaceSubTile
        },
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "pain_chip_bg",
    )
    val fg by animateColorAsState(
        targetValue = when {
            selected && isDark -> Color(0xFFFDBA74)
            selected -> Color(0xFFC2410C)
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "pain_chip_fg",
    )
    val border by animateColorAsState(
        targetValue = if (selected) activeAccent else Color.Transparent,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "pain_chip_border",
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(ScrenaTheme.radius.sm),
        color = bg,
        border = if (selected) BorderStroke(1.4.dp, border) else null,
        modifier = modifier
            .defaultMinSize(minHeight = ScrenaTheme.spacing.minTouchTarget)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = ScrenaTheme.textScale.caption1.copy(
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = fg,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Layar opsional "Tambah keluhan lain" (K13): hanya dibuka bila pengguna mengetuk tombol opsional
 * di Langkah 4. Pertanyaan yang sudah dijawab di jalur pertama tidak akan diulang.
 */
@Composable
fun AdditionalComplaintStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    var pendingSecondary by rememberSaveable(state.sessionUuid) { mutableStateOf<String?>(null) }
    val excluded = remember(state.primaryCategory) { setOfNotNull(state.primaryCategory) }

    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
        Text(
            text = stringResource(R.string.screening_additional_title),
            style = ScrenaTheme.textScale.title1,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.screening_additional_subtitle),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    ComplaintOptionGrid(
        selectedCategories = setOfNotNull(pendingSecondary),
        onToggleCategory = { code ->
            pendingSecondary = if (pendingSecondary == code) null else code
        },
        excludedCodes = excluded,
        singleSelect = true,
        headerText = stringResource(R.string.screening_additional_grid_header),
    )

    Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

    val continueLabel = pendingSecondary?.let {
        stringResource(R.string.screening_additional_continue_btn, complaintLabel(it))
    } ?: stringResource(R.string.action_continue)

    ScrenaPrimaryButton(
        text = continueLabel,
        enabled = pendingSecondary != null,
        pill = true,
        onClick = { pendingSecondary?.let { vm.onEvent(ScreeningEvent.SelectAdditionalComplaint(it)) } },
    )

    ScrenaSecondaryButton(
        text = stringResource(R.string.screening_additional_finish_btn),
        pill = true,
        onClick = { vm.onEvent(ScreeningEvent.ConfirmContextAndEvaluate) },
    )
}
