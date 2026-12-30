package com.example.healio.ui.screening

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.healio.ui.components.Body3DViewMode
import com.example.healio.ui.components.InteractiveBody3DView
import com.example.healio.ui.components.findNearestBody3DTorsoHotspot

/**
 * Wrapper kompatibilitas Langkah 1/4 menuju [InteractiveBody3DView] mode [Body3DViewMode.TORSO_OVERVIEW]
 * agar seluruh pemanggil dan unit test tetap bekerja mulus tanpa perubahan kontrak.
 */
@Composable
fun ComplaintAnatomyCard(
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

/** Mengembalikan kode kategori keluhan bila titik sentuh (0..1) mengenai salah satu area anatomi 3D. */
internal fun findTappedAnatomyZone(tapXFrac: Float, tapYFrac: Float): String? =
    findNearestBody3DTorsoHotspot(tapXFrac, tapYFrac)
