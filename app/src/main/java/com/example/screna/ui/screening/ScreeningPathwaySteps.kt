package com.example.screna.ui.screening

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.screna.R
import com.example.screna.domain.COMPLAINT_CATEGORIES
import com.example.screna.domain.complaintLabel
import com.example.screna.domain.engine.PainLocationOption
import com.example.screna.domain.engine.ScreeningPathwayCatalog
import com.example.screna.ui.components.Body3DViewMode
import com.example.screna.ui.components.InteractiveBody3DView
import com.example.screna.ui.theme.ScrenaTheme

/**
 * Pertanyaan pembuka pengarah khusus Jalur D ("Tunjuk lokasi nyeri" pada peta anatomi abdomen 3D).
 * Di K13, Jalur A tidak lagi memiliki pembuka redundan.
 */
@Composable
fun PathwayOpenerStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    if (state.activeCategory == ScreeningPathwayCatalog.CAT_ABDOMINAL) {
        AbdominalPainLocationStep(state, vm)
    } else {
        AestheticWhitePillButton(
            text = stringResource(R.string.action_continue),
            onClick = { vm.onEvent(ScreeningEvent.ConfirmPathwayOpener) },
        )
    }
}

@Composable
private fun AbdominalPainLocationStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    AestheticStepHeading(
        title = stringResource(R.string.screening_opener_pain_title),
        subtitle = stringResource(R.string.screening_opener_pain_subtitle),
    )

    // Peta anatomi abdomen 3D tubuh manusia asli dengan putar 360 derajat & zoom otomatis
    InteractiveBody3DView(
        mode = Body3DViewMode.ABDOMEN_MAP,
        selectedPainLocation = state.painLocation,
        onSelectPainLocation = { vm.onEvent(ScreeningEvent.SelectPainLocation(it)) },
        onColoredCanvas = true,
    )

    // Grid lokasi nyeri simetris (tinggi & radius seragam 20dp, teks rata tengah tetap)
    val gridLocations = remember { PainLocationOption.entries.filter { it != PainLocationOption.DIFFUSE } }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        gridLocations.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { loc ->
                    AestheticDashedPill(
                        title = loc.label,
                        selected = state.painLocation == loc,
                        compactGrid = true,
                        onClick = { vm.onEvent(ScreeningEvent.SelectPainLocation(loc)) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
        AestheticDashedPill(
            title = PainLocationOption.DIFFUSE.label,
            selected = state.painLocation == PainLocationOption.DIFFUSE,
            uniformCornerRadius = 20.dp,
            onClick = { vm.onEvent(ScreeningEvent.SelectPainLocation(PainLocationOption.DIFFUSE)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    state.painLocation?.let { loc ->
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "${loc.label}: ${loc.hint}",
                style = ScrenaTheme.textScale.caption1.copy(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }

    Spacer(Modifier.height(4.dp))

    AestheticWhitePillButton(
        text = stringResource(R.string.screening_opener_next_btn),
        enabled = state.painLocation != null,
        onClick = { vm.onEvent(ScreeningEvent.ConfirmPathwayOpener) },
    )
}

/**
 * Layar opsional "Tambah keluhan lain" (K13): hanya dibuka bila pengguna mengetuk tombol opsional
 * di Langkah 4. Pertanyaan yang sudah dijawab di jalur pertama tidak akan diulang.
 */
@Composable
fun AdditionalComplaintStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    var pendingSecondary by rememberSaveable(state.sessionUuid) { mutableStateOf<String?>(null) }
    val excluded = remember(state.primaryCategory) { setOfNotNull(state.primaryCategory) }
    val remainingCategories = remember(excluded) {
        COMPLAINT_CATEGORIES.filterNot { it.code in excluded }
    }

    AestheticStepHeading(
        title = stringResource(R.string.screening_additional_title),
        subtitle = stringResource(R.string.screening_additional_subtitle),
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        remainingCategories.forEach { cat ->
            val style = complaintVisualStyle(cat.code)
            AestheticDashedPill(
                title = cat.label,
                subtitle = cat.hint,
                leadingDrawableRes = style.organIconRes,
                selected = pendingSecondary == cat.code,
                onClick = {
                    pendingSecondary = if (pendingSecondary == cat.code) null else cat.code
                },
            )
        }
    }

    Spacer(Modifier.height(4.dp))

    val continueLabel = pendingSecondary?.let {
        stringResource(R.string.screening_additional_continue_btn, complaintLabel(it))
    } ?: stringResource(R.string.action_continue)

    AestheticWhitePillButton(
        text = continueLabel,
        enabled = pendingSecondary != null,
        onClick = { pendingSecondary?.let { vm.onEvent(ScreeningEvent.SelectAdditionalComplaint(it)) } },
    )

    AestheticTranslucentPillButton(
        text = stringResource(R.string.screening_additional_finish_btn),
        onClick = { vm.onEvent(ScreeningEvent.ConfirmContextAndEvaluate) },
    )
}

