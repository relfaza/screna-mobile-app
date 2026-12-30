package com.example.screna.ui.screening

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.screna.domain.engine.PainLocationOption
import com.example.screna.ui.components.Body3DViewMode
import com.example.screna.ui.components.InteractiveBody3DView
import com.example.screna.ui.components.findNearestBody3DTorsoHotspot

/**
 * Delegasi tipis menuju komponen terpusat [InteractiveBody3DView] agar seluruh layar anatomi
 * di aplikasi Screna memakai satu sumber kebenaran visual 3D yang 100% seragam.
 */
@Composable
fun TorsoAnatomy3DCard(
    selectedCategories: Set<String>,
    onToggleCategory: (String) -> Unit,
    modifier: Modifier = Modifier,
    onColoredCanvas: Boolean = false,
) {
    InteractiveBody3DView(
        mode = Body3DViewMode.TORSO_OVERVIEW,
        selectedCategories = selectedCategories,
        onToggleCategory = onToggleCategory,
        onColoredCanvas = onColoredCanvas,
        modifier = modifier,
    )
}

@Composable
fun AbdomenAnatomy3DCard(
    selected: PainLocationOption?,
    onSelect: (PainLocationOption) -> Unit,
    modifier: Modifier = Modifier,
    onColoredCanvas: Boolean = false,
) {
    InteractiveBody3DView(
        mode = Body3DViewMode.ABDOMEN_MAP,
        selectedPainLocation = selected,
        onSelectPainLocation = onSelect,
        onColoredCanvas = onColoredCanvas,
        modifier = modifier,
    )
}

internal fun findNearestTorsoHotspot(tapXFrac: Float, tapYFrac: Float): String? =
    findNearestBody3DTorsoHotspot(tapXFrac, tapYFrac)
