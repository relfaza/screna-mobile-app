package com.example.healio.ui.screening

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.healio.R
import com.example.healio.ui.theme.LocalScrenaColors

/**
 * Ilustrasi vektor medis ringan untuk Skala Feses Bristol Tipe 1–7 (UX-03).
 * Digambar dengan Compose Canvas (0 aset raster, tajam di semua kepadatan layar, adaptif tema Terang/Gelap).
 */
@Composable
fun BristolStoolIllustration(
    typeNumber: Int,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalScrenaColors.current.isDark
    val fill = when (typeNumber) {
        1, 2 -> if (isDark) Color(0xFFB68B66) else Color(0xFF6D4C3D)
        3, 4 -> if (isDark) Color(0xFFC59B76) else Color(0xFF845C46)
        5, 6 -> if (isDark) Color(0xFFD1AE8A) else Color(0xFF9C7254)
        else -> if (isDark) Color(0xFF80CBC4) else Color(0xFF4F8A8B)
    }
    val detailColor = if (isDark) Color(0xFF1F2C2C) else Color(0xFF4A3226)
    val surfaceBg = MaterialTheme.colorScheme.surfaceVariant

    val description = stringResource(R.string.bristol_cd_illustration, typeNumber)

    Canvas(
        modifier = modifier
            .size(width = 64.dp, height = 40.dp)
            .semantics { contentDescription = description },
    ) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = surfaceBg,
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )

        when (typeNumber) {
            1 -> {
                // Tipe 1: Butiran keras terpisah seperti kacang
                val r = h * 0.14f
                val points = listOf(
                    Offset(w * 0.22f, h * 0.36f),
                    Offset(w * 0.44f, h * 0.62f),
                    Offset(w * 0.54f, h * 0.32f),
                    Offset(w * 0.76f, h * 0.56f),
                    Offset(w * 0.28f, h * 0.68f),
                )
                points.forEach { pt -> drawCircle(color = fill, radius = r, center = pt) }
            }

            2 -> {
                // Tipe 2: Berbentuk sosis namun bergumpal-gumpal keras
                val r = h * 0.20f
                val centers = listOf(
                    Offset(w * 0.20f, h * 0.52f),
                    Offset(w * 0.34f, h * 0.44f),
                    Offset(w * 0.48f, h * 0.55f),
                    Offset(w * 0.63f, h * 0.45f),
                    Offset(w * 0.78f, h * 0.53f),
                )
                centers.forEach { pt -> drawCircle(color = fill, radius = r, center = pt) }
                centers.dropLast(1).forEachIndexed { i, pt ->
                    drawCircle(
                        color = detailColor.copy(alpha = 0.25f),
                        radius = r * 0.9f,
                        center = Offset((pt.x + centers[i + 1].x) / 2f, h * 0.5f),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }

            3 -> {
                // Tipe 3: Bentuk sosis dengan retakan halus di permukaan
                val rectTop = h * 0.30f
                val rectHeight = h * 0.40f
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(w * 0.12f, rectTop),
                    size = Size(w * 0.76f, rectHeight),
                    cornerRadius = CornerRadius(rectHeight / 2f, rectHeight / 2f),
                )
                val cracks = listOf(0.30f, 0.48f, 0.66f)
                cracks.forEach { xRatio ->
                    drawLine(
                        color = detailColor.copy(alpha = 0.55f),
                        start = Offset(w * xRatio, rectTop + rectHeight * 0.15f),
                        end = Offset(w * (xRatio + 0.04f), rectTop + rectHeight * 0.78f),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            4 -> {
                // Tipe 4: Halus, lunak, melengkung seperti sosis/ular (normal ideal)
                val path = Path().apply {
                    moveTo(w * 0.16f, h * 0.58f)
                    cubicTo(w * 0.36f, h * 0.28f, w * 0.64f, h * 0.72f, w * 0.84f, h * 0.42f)
                }
                drawPath(
                    path = path,
                    color = fill,
                    style = Stroke(width = h * 0.32f, cap = StrokeCap.Round),
                )
            }

            5 -> {
                // Tipe 5: Potongan lunak bertepi jelas
                val blobH = h * 0.34f
                val blobW = w * 0.22f
                listOf(
                    Offset(w * 0.12f, h * 0.34f),
                    Offset(w * 0.40f, h * 0.30f),
                    Offset(w * 0.67f, h * 0.38f),
                ).forEach { pos ->
                    drawRoundRect(
                        color = fill,
                        topLeft = pos,
                        size = Size(blobW, blobH),
                        cornerRadius = CornerRadius(blobH / 2f, blobH / 2f),
                    )
                }
            }

            6 -> {
                // Tipe 6: Lembek/bubur dengan tepi tidak beraturan
                val patches = listOf(
                    Triple(0.22f, 0.52f, 0.18f),
                    Triple(0.36f, 0.44f, 0.21f),
                    Triple(0.50f, 0.56f, 0.19f),
                    Triple(0.64f, 0.46f, 0.20f),
                    Triple(0.76f, 0.58f, 0.15f),
                    Triple(0.30f, 0.64f, 0.14f),
                    Triple(0.56f, 0.36f, 0.13f),
                )
                patches.forEach { (xr, yr, rr) ->
                    drawCircle(color = fill.copy(alpha = 0.85f), radius = h * rr, center = Offset(w * xr, h * yr))
                }
            }

            else -> {
                // Tipe 7: Cair sepenuhnya tanpa bagian padat
                val wave1 = Path().apply {
                    moveTo(w * 0.14f, h * 0.45f)
                    cubicTo(w * 0.30f, h * 0.30f, w * 0.46f, h * 0.60f, w * 0.62f, h * 0.45f)
                    cubicTo(w * 0.72f, h * 0.36f, w * 0.80f, h * 0.52f, w * 0.86f, h * 0.46f)
                }
                val wave2 = Path().apply {
                    moveTo(w * 0.18f, h * 0.65f)
                    cubicTo(w * 0.34f, h * 0.52f, w * 0.52f, h * 0.78f, w * 0.82f, h * 0.62f)
                }
                drawPath(wave1, color = fill, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
                drawPath(wave2, color = fill.copy(alpha = 0.7f), style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(color = fill, radius = 2.2.dp.toPx(), center = Offset(w * 0.30f, h * 0.26f))
                drawCircle(color = fill, radius = 1.8.dp.toPx(), center = Offset(w * 0.70f, h * 0.28f))
            }
        }
    }
}

/** Label ringkas kategori medis Bristol untuk membantu pasien awam. */
@Composable
fun bristolCategoryHint(typeNumber: Int): String = stringResource(
    when (typeNumber) {
        1, 2 -> R.string.bristol_hint_hard
        3, 4 -> R.string.bristol_hint_normal
        5 -> R.string.bristol_hint_low_fiber
        else -> R.string.bristol_hint_loose
    }
)
