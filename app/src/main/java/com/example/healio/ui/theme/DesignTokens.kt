package com.example.healio.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Grid jarak berbasis 4/8 dp — ruang napas lega dan konsisten di seluruh layar. */
@Immutable
data class ScrenaSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val screenHorizontal: Dp = 20.dp,
    val screenVertical: Dp = 16.dp,
    val cardPadding: Dp = 18.dp,
    val sectionGap: Dp = 24.dp,
    val itemGap: Dp = 12.dp,
    val minTouchTarget: Dp = 48.dp,
    val buttonHeight: Dp = 52.dp,
    val compactButtonHeight: Dp = 44.dp,
    val maxContentWidth: Dp = 640.dp,
)

/** Skala sudut membulat Apple HIG: 22dp kartu besar, 16dp kartu grid/sub-tile, pill untuk tombol & badge. */
@Immutable
data class ScrenaRadius(
    val xs: Dp = 8.dp,
    val sm: Dp = 16.dp,
    val button: Dp = 999.dp,
    val input: Dp = 16.dp,
    val card: Dp = 22.dp,
    val heroCard: Dp = 22.dp,
    val dialog: Dp = 24.dp,
    val sheet: Dp = 28.dp,
    val pill: Dp = 999.dp,
)

val ScrenaMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Kedalaman halus — tidak menggunakan shadow tebal dekoratif. */
@Immutable
data class ScrenaElevation(
    val none: Dp = 0.dp,
    val subtle: Dp = 1.dp,
    val card: Dp = 2.dp,
    val floating: Dp = 6.dp,
    val modal: Dp = 12.dp,
)

/** Ukuran ikon outline seragam agar stroke visual konsisten di seluruh layar. */
@Immutable
data class ScrenaIconSize(
    val xs: Dp = 16.dp,
    val sm: Dp = 18.dp,
    val md: Dp = 22.dp,
    val lg: Dp = 26.dp,
    val xl: Dp = 32.dp,
    val hero: Dp = 44.dp,
)

/** Durasi & kurva gerak lembut (150-300ms), scale tekan 0.97, selalu menghormati reduce-animations OS. */
@Immutable
data class ScrenaMotion(
    val fastMs: Int = 150,
    val normalMs: Int = 240,
    val emphasizedMs: Int = 300,
    val staggerStepMs: Int = 32,
    val pressScale: Float = 0.97f,
    val standardEasing: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f),
    val exitEasing: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f),
) {
    fun <T> standardTween(reducedMotion: Boolean, durationMs: Int = normalMs): TweenSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else durationMs, easing = standardEasing)

    fun <T> fastTween(reducedMotion: Boolean): TweenSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else fastMs, easing = standardEasing)

    fun <T> exitTween(reducedMotion: Boolean): TweenSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else fastMs, easing = exitEasing)

    /** Spring lembut ala iOS untuk animasi scale tekan (0.97) pada kartu dan tombol. */
    fun pressSpring(reducedMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reducedMotion) snap()
        else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
}

/**
 * Memeriksa pengaturan sistem "Remove animations / Animator duration scale = 0".
 * Mengembalikan true bila pengguna mematikan animasi di pengaturan aksesibilitas perangkat.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        scale <= 0f
    }
}
