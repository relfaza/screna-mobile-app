package com.example.healio.ui.screening

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.healio.R
import com.example.healio.domain.complaintLabel
import com.example.healio.domain.engine.ChestOpenerChoice
import com.example.healio.domain.engine.PainLocationOption
import com.example.healio.domain.engine.ScreeningPathwayCatalog
import com.example.healio.ui.components.ScrenaBadgeTone
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaCheckRow
import com.example.healio.ui.components.ScrenaFilterChip
import com.example.healio.ui.components.ScrenaPillBadge
import com.example.healio.ui.components.ScrenaPrimaryButton
import com.example.healio.ui.components.ScrenaSecondaryButton
import com.example.healio.ui.components.ScrenaTextField
import com.example.healio.ui.components.ScrenaTintedCard
import com.example.healio.ui.theme.ScrenaTheme

/**
 * Layar Pemicu per jalur (K10, T36): centang pemicu dalam 3 hari terakhir (E01–E08, E10; E05 3 bulan)
 * dan input opsional E09 (jam terakhir makan/minum) untuk Jalur D (Nyeri Perut).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TriggersStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    val activeLabel = complaintLabel(state.activeCategory)

    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
        ScrenaPillBadge(
            text = stringResource(R.string.screening_triggers_pathway_badge, activeLabel),
            tone = ScrenaBadgeTone.CYAN,
        )
        Text(
            text = stringResource(R.string.screening_triggers_title),
            style = ScrenaTheme.textScale.title1,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.screening_triggers_subtitle),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (state.activeTriggerOptions.isNotEmpty()) {
        ScrenaCard {
            state.activeTriggerOptions.forEach { opt ->
                val subtitle = if (opt.code == "E05") {
                    "${opt.timeframeNote} · ${opt.description}"
                } else {
                    opt.description
                }
                ScrenaCheckRow(
                    checked = opt.code in state.selectedTriggers,
                    onCheckedChange = { vm.onEvent(ScreeningEvent.ToggleTrigger(opt.code)) },
                    title = opt.title,
                    subtitle = subtitle,
                )
            }
        }
    }

    // E09: Jam terakhir makan & minum (khusus Jalur D — hanya untuk ringkasan IGD)
    if (state.showLastMealInput) {
        ScrenaCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Restaurant,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                )
                Text(
                    text = stringResource(R.string.screening_e09_title),
                    style = ScrenaTheme.textScale.headline,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = stringResource(R.string.screening_e09_desc),
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs),
            ) {
                ScreeningPathwayCatalog.LAST_MEAL_QUICK_OPTIONS.forEach { option ->
                    ScrenaFilterChip(
                        label = option,
                        selected = state.lastMealTime == option,
                        onClick = {
                            val next = if (state.lastMealTime == option) "" else option
                            vm.onEvent(ScreeningEvent.SetLastMealTime(next))
                        },
                    )
                }
            }
            ScrenaTextField(
                value = state.lastMealTime,
                onValueChange = { vm.onEvent(ScreeningEvent.SetLastMealTime(it)) },
                label = stringResource(R.string.screening_e09_field_label),
                placeholder = stringResource(R.string.screening_e09_field_placeholder),
            )
        }
    }

    Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

    ScrenaPrimaryButton(
        text = stringResource(R.string.screening_triggers_next_btn),
        onClick = { vm.onEvent(ScreeningEvent.ConfirmTriggers) },
    )
}

/**
 * Pertanyaan pembuka pengarah khusus Jalur A ("Rasanya paling seperti apa?")
 * dan Jalur D ("Tunjuk lokasi nyeri" di gambar perut).
 */
@Composable
fun PathwayOpenerStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    when (state.activeCategory) {
        ScreeningPathwayCatalog.CAT_CHEST -> ChestOpenerStep(state, vm)
        ScreeningPathwayCatalog.CAT_ABDOMINAL -> AbdominalPainLocationStep(state, vm)
        else -> {
            ScrenaPrimaryButton(
                text = stringResource(R.string.action_continue),
                onClick = { vm.onEvent(ScreeningEvent.ConfirmPathwayOpener) },
            )
        }
    }
}

@Composable
private fun ChestOpenerStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
        Text(
            text = stringResource(R.string.screening_opener_chest_title),
            style = ScrenaTheme.textScale.title1,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.screening_opener_chest_subtitle),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    ChestOpenerChoice.entries.forEach { choice ->
        val selected = state.chestOpener == choice
        val content: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = choice.title,
                        style = ScrenaTheme.textScale.headline,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = choice.subtitle,
                        style = ScrenaTheme.textScale.footnote,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = stringResource(R.string.screening_complaint_cd_selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(ScrenaTheme.iconSize.md),
                    )
                }
            }
        }
        if (selected) {
            ScrenaTintedCard(onClick = { vm.onEvent(ScreeningEvent.SelectChestOpener(choice)) }) { content() }
        } else {
            ScrenaCard(onClick = { vm.onEvent(ScreeningEvent.SelectChestOpener(choice)) }) { content() }
        }
    }

    Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

    ScrenaPrimaryButton(
        text = stringResource(R.string.screening_opener_next_btn),
        enabled = state.chestOpener != null,
        onClick = { vm.onEvent(ScreeningEvent.ConfirmPathwayOpener) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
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

    PainLocationDiagramCard(
        selected = state.painLocation,
        onSelect = { vm.onEvent(ScreeningEvent.SelectPainLocation(it)) },
    )

    ScrenaCard {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
        ) {
            PainLocationOption.entries.forEach { loc ->
                ScrenaFilterChip(
                    label = loc.label,
                    selected = state.painLocation == loc,
                    onClick = { vm.onEvent(ScreeningEvent.SelectPainLocation(loc)) },
                )
            }
        }
        state.painLocation?.let { loc ->
            Text(
                text = "${loc.label}: ${loc.hint}",
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }

    Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

    ScrenaPrimaryButton(
        text = stringResource(R.string.screening_opener_next_btn),
        enabled = state.painLocation != null,
        onClick = { vm.onEvent(ScreeningEvent.ConfirmPathwayOpener) },
    )
}

/** Diagram interaktif lokasi nyeri perut untuk Jalur D (5 zona sentuh: ulu hati, pusar, kanan bawah, kiri bawah, menyebar). */
@Composable
private fun PainLocationDiagramCard(
    selected: PainLocationOption?,
    onSelect: (PainLocationOption) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val danger = ScrenaTheme.colors.dangerSolid
    val outlineColor = ScrenaTheme.colors.hairline
    val bodyFill = ScrenaTheme.colors.surfaceSubtle

    ScrenaCard(contentPadding = ScrenaTheme.spacing.md) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.45f)
                .clip(RoundedCornerShape(14.dp))
                .background(ScrenaTheme.colors.surfaceTinted.copy(alpha = 0.45f))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val x = offset.x / size.width.coerceAtLeast(1)
                        val y = offset.y / size.height.coerceAtLeast(1)
                        val hit = when {
                            y < 0.38f && x in 0.30f..0.70f -> PainLocationOption.EPIGASTRIC
                            y in 0.38f..0.60f && x in 0.35f..0.65f -> PainLocationOption.UMBILICAL
                            // Sisi kanan pasien = sisi kiri pada tampilan depan anatomi
                            y >= 0.56f && x < 0.48f -> PainLocationOption.RLQ
                            y >= 0.56f && x > 0.52f -> PainLocationOption.LLQ
                            else -> PainLocationOption.DIFFUSE
                        }
                        onSelect(hit)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f

                // Siluet torso perut sederhana & bersih
                val torsoPath = Path().apply {
                    moveTo(cx - w * 0.28f, h * 0.08f)
                    lineTo(cx + w * 0.28f, h * 0.08f)
                    cubicTo(cx + w * 0.26f, h * 0.36f, cx + w * 0.24f, h * 0.62f, cx + w * 0.28f, h * 0.92f)
                    lineTo(cx - w * 0.28f, h * 0.92f)
                    cubicTo(cx - w * 0.24f, h * 0.62f, cx - w * 0.26f, h * 0.36f, cx - w * 0.28f, h * 0.08f)
                    close()
                }
                drawPath(torsoPath, color = bodyFill)
                drawPath(torsoPath, color = outlineColor, style = Stroke(width = 1.5.dp.toPx()))

                // Sorotan menyebar
                if (selected == PainLocationOption.DIFFUSE) {
                    drawRoundRect(
                        color = primary.copy(alpha = 0.22f),
                        topLeft = Offset(cx - w * 0.22f, h * 0.16f),
                        size = Size(w * 0.44f, h * 0.68f),
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    )
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(cx - w * 0.22f, h * 0.16f),
                        size = Size(w * 0.44f, h * 0.68f),
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }

                data class ZoneDot(val opt: PainLocationOption, val x: Float, val y: Float, val accent: Color)
                val zones = listOf(
                    ZoneDot(PainLocationOption.EPIGASTRIC, cx, h * 0.26f, primary),
                    ZoneDot(PainLocationOption.UMBILICAL, cx, h * 0.49f, primary),
                    // Kanan bawah pasien (sisi kiri pengamat, seperti cermin medis)
                    ZoneDot(PainLocationOption.RLQ, cx - w * 0.12f, h * 0.72f, danger),
                    ZoneDot(PainLocationOption.LLQ, cx + w * 0.12f, h * 0.72f, primary),
                )

                zones.forEach { z ->
                    val active = selected == z.opt
                    val radius = if (active) 18.dp.toPx() else 13.dp.toPx()
                    drawCircle(
                        color = if (active) z.accent.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.75f),
                        radius = radius,
                        center = Offset(z.x, z.y),
                    )
                    drawCircle(
                        color = if (active) z.accent else outlineColor,
                        radius = radius,
                        center = Offset(z.x, z.y),
                        style = Stroke(width = if (active) 2.2.dp.toPx() else 1.2.dp.toPx()),
                    )
                    drawCircle(
                        color = if (active) z.accent else primary.copy(alpha = 0.5f),
                        radius = if (active) 5.dp.toPx() else 3.5.dp.toPx(),
                        center = Offset(z.x, z.y),
                    )
                }
            }

            // Label orientasi kanan/kiri tubuh pasien
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.screening_pain_side_right),
                    style = ScrenaTheme.textScale.caption2.copy(fontWeight = FontWeight.Medium),
                    color = ScrenaTheme.colors.textTertiary,
                )
                Text(
                    text = stringResource(R.string.screening_pain_side_left),
                    style = ScrenaTheme.textScale.caption2.copy(fontWeight = FontWeight.Medium),
                    color = ScrenaTheme.colors.textTertiary,
                )
            }
        }
    }
}

/**
 * Layar "Ada keluhan lain juga?" (K10): pasien bisa langsung melihat hasil skrining
 * atau menambahkan 1 keluhan kedua tanpa mengulang pertanyaan yang sudah dijawab.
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

    ScrenaPrimaryButton(
        text = stringResource(R.string.screening_additional_finish_btn),
        onClick = { vm.onEvent(ScreeningEvent.FinishWithoutAdditionalComplaint) },
    )

    Surface(
        shape = RoundedCornerShape(ScrenaTheme.radius.card),
        color = Color.Transparent,
        border = BorderStroke(0.dp, Color.Transparent),
    ) {
        ComplaintOptionGrid(
            selectedCategories = setOfNotNull(pendingSecondary),
            onToggleCategory = { code ->
                pendingSecondary = if (pendingSecondary == code) null else code
            },
            excludedCodes = excluded,
            singleSelect = true,
            headerText = stringResource(R.string.screening_additional_grid_header),
        )
    }

    if (pendingSecondary != null) {
        ScrenaSecondaryButton(
            text = stringResource(
                R.string.screening_additional_continue_btn,
                complaintLabel(pendingSecondary),
            ),
            onClick = {
                val chosen = pendingSecondary ?: return@ScrenaSecondaryButton
                vm.onEvent(ScreeningEvent.SelectAdditionalComplaint(chosen))
            },
        )
    }
}
