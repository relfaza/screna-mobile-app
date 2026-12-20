package com.example.healio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

val LocalScrenaColors = staticCompositionLocalOf { LightExtendedColors }
val LocalScrenaSpacing = staticCompositionLocalOf { ScrenaSpacing() }
val LocalScrenaRadius = staticCompositionLocalOf { ScrenaRadius() }
val LocalScrenaElevation = staticCompositionLocalOf { ScrenaElevation() }
val LocalScrenaIconSize = staticCompositionLocalOf { ScrenaIconSize() }
val LocalScrenaMotion = staticCompositionLocalOf { ScrenaMotion() }
val LocalScrenaTextScale = staticCompositionLocalOf { DefaultScrenaTextScale }

/**
 * Satu sumber kebenaran token desain Screna.
 * Gunakan `ScrenaTheme.colors`, `ScrenaTheme.spacing`, `ScrenaTheme.radius`, `ScrenaTheme.textScale`, dll.
 */
object ScrenaTheme {
    val colors: ScrenaExtendedColors
        @Composable @ReadOnlyComposable get() = LocalScrenaColors.current

    val spacing: ScrenaSpacing
        @Composable @ReadOnlyComposable get() = LocalScrenaSpacing.current

    val radius: ScrenaRadius
        @Composable @ReadOnlyComposable get() = LocalScrenaRadius.current

    val elevation: ScrenaElevation
        @Composable @ReadOnlyComposable get() = LocalScrenaElevation.current

    val iconSize: ScrenaIconSize
        @Composable @ReadOnlyComposable get() = LocalScrenaIconSize.current

    val motion: ScrenaMotion
        @Composable @ReadOnlyComposable get() = LocalScrenaMotion.current

    val textScale: ScrenaTextScale
        @Composable @ReadOnlyComposable get() = LocalScrenaTextScale.current
}

// ------------------------------------------------------------------
// Alias backward-compatible (diarahkan penuh ke palet Deep Medical Cyan)
// agar seluruh layar tetap konsisten & buildable selama migrasi bertahap.
// ------------------------------------------------------------------

val HealioTeal: Color = ScrenaPalette.Cyan650
val HealioTealDark: Color = ScrenaPalette.Cyan700
val DangerRed: Color = ScrenaPalette.DangerSolidLight

val HealioTealLight: Color
    @Composable @ReadOnlyComposable get() = LocalScrenaColors.current.cyanTint

val DangerBg: Color
    @Composable @ReadOnlyComposable get() = LocalScrenaColors.current.dangerBg

val DangerText: Color
    @Composable @ReadOnlyComposable get() = LocalScrenaColors.current.dangerFg

val WarnBg: Color
    @Composable @ReadOnlyComposable get() = LocalScrenaColors.current.warnBg

val WarnText: Color
    @Composable @ReadOnlyComposable get() = LocalScrenaColors.current.warnFg

/**
 * Tema utama aplikasi Screna (nama fungsi [HealioTheme] dipertahankan untuk kompatibilitas K8).
 */
@Composable
fun HealioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) ScrenaDarkColorScheme else ScrenaLightColorScheme
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors
    CompositionLocalProvider(
        LocalScrenaColors provides extended,
        LocalScrenaSpacing provides ScrenaSpacing(),
        LocalScrenaRadius provides ScrenaRadius(),
        LocalScrenaElevation provides ScrenaElevation(),
        LocalScrenaIconSize provides ScrenaIconSize(),
        LocalScrenaMotion provides ScrenaMotion(),
        LocalScrenaTextScale provides DefaultScrenaTextScale,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ScrenaMaterialTypography,
            shapes = ScrenaMaterialShapes,
            content = content,
        )
    }
}

/**
 * Pasangan warna (background, foreground/border) kartu & chip triase T1/T2/T3 yang adaptif Light/Dark.
 */
@Composable
@ReadOnlyComposable
fun triageSurfaceColors(
    code: String,
    kbColorHex: String? = null,
    kbBgHex: String? = null,
): Pair<Color, Color> {
    val ext = LocalScrenaColors.current
    if (ext.isDark) {
        return when (code) {
            "T1" -> ext.triageT1Bg to ext.triageT1Fg
            "T2" -> ext.triageT2Bg to ext.triageT2Fg
            else -> ext.triageT3Bg to ext.triageT3Fg
        }
    }
    return when (code) {
        "T1" -> ext.triageT1Bg to ext.triageT1Fg
        "T2" -> ext.triageT2Bg to ext.triageT2Fg
        "T3" -> ext.triageT3Bg to ext.triageT3Fg
        else -> {
            val bg = kbBgHex?.let { hexColor(it, ext.cyanTint) } ?: ext.cyanTint
            val fg = kbColorHex?.let { hexColor(it, ext.onCyanTint) } ?: ext.onCyanTint
            bg to fg
        }
    }
}

/** Warna badge solid T1/T2/T3 yang kontras tinggi dengan teks putih. */
@Composable
@ReadOnlyComposable
fun triageBadgeColor(code: String): Color {
    val ext = LocalScrenaColors.current
    return when (code) {
        "T1" -> ext.triageT1Badge
        "T2" -> ext.triageT2Badge
        else -> ext.triageT3Badge
    }
}

/** Warna heksadesimal dari basis pengetahuan (#RRGGBB). */
fun hexColor(hex: String?, fallback: Color = ScrenaPalette.Cyan650): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(fallback)

/** Membatasi lebar konten utama maksimal 640dp terpusat pada layar tablet/landscape (UX-04). */
@Composable
fun Modifier.responsiveContentWidth(): Modifier =
    this.widthIn(max = ScrenaTheme.spacing.maxContentWidth).fillMaxWidth()
