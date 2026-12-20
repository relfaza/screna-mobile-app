package com.example.healio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val HealioTeal = Color(0xFF0E7C7B)
val HealioTealDark = Color(0xFF095453)
val DangerRed = Color(0xFFC62828)

private val LightTealTint = Color(0xFFE7F4F4)
private val LightDangerBg = Color(0xFFFDECEA)
private val LightWarnBg = Color(0xFFFFF4E0)
private val LightWarnText = Color(0xFF7A4A00)

private val DarkTealPrimary = Color(0xFF4FD1C5)
private val DarkTealContainer = Color(0xFF133A3A)
private val DarkDangerBg = Color(0xFF3E1618)
private val DarkDangerText = Color(0xFFFF8A80)
private val DarkWarnBg = Color(0xFF38280D)
private val DarkWarnText = Color(0xFFFFCC80)

@Immutable
data class ScrenaExtendedColors(
    val isDark: Boolean,
    val tealTint: Color,
    val dangerBg: Color,
    val dangerText: Color,
    val warnBg: Color,
    val warnText: Color,
    val triageT1Bg: Color,
    val triageT1Fg: Color,
    val triageT2Bg: Color,
    val triageT2Fg: Color,
    val triageT3Bg: Color,
    val triageT3Fg: Color,
)

private val LightExtendedColors = ScrenaExtendedColors(
    isDark = false,
    tealTint = LightTealTint,
    dangerBg = LightDangerBg,
    dangerText = DangerRed,
    warnBg = LightWarnBg,
    warnText = LightWarnText,
    triageT1Bg = LightDangerBg,
    triageT1Fg = DangerRed,
    triageT2Bg = LightWarnBg,
    triageT2Fg = Color(0xFFB26A00),
    triageT3Bg = Color(0xFFE8F5E9),
    triageT3Fg = Color(0xFF2E7D32),
)

private val DarkExtendedColors = ScrenaExtendedColors(
    isDark = true,
    tealTint = DarkTealContainer,
    dangerBg = DarkDangerBg,
    dangerText = DarkDangerText,
    warnBg = DarkWarnBg,
    warnText = DarkWarnText,
    triageT1Bg = DarkDangerBg,
    triageT1Fg = DarkDangerText,
    triageT2Bg = DarkWarnBg,
    triageT2Fg = DarkWarnText,
    triageT3Bg = Color(0xFF132E1C),
    triageT3Fg = Color(0xFF81C784),
)

val LocalScrenaColors = staticCompositionLocalOf { LightExtendedColors }

/** Token warna semantik adaptif terhadap tema Terang & Gelap (UX-01). */
val HealioTealLight: Color
    @Composable @ReadOnlyComposable get() = LocalScrenaColors.current.tealTint

val DangerBg: Color
    @Composable @ReadOnlyComposable get() = LocalScrenaColors.current.dangerBg

val DangerText: Color
    @Composable @ReadOnlyComposable get() = LocalScrenaColors.current.dangerText

val WarnBg: Color
    @Composable @ReadOnlyComposable get() = LocalScrenaColors.current.warnBg

val WarnText: Color
    @Composable @ReadOnlyComposable get() = LocalScrenaColors.current.warnText

private val LightColors = lightColorScheme(
    primary = HealioTeal,
    onPrimary = Color.White,
    primaryContainer = LightTealTint,
    onPrimaryContainer = HealioTealDark,
    secondary = HealioTealDark,
    onSecondary = Color.White,
    secondaryContainer = LightTealTint,
    onSecondaryContainer = HealioTealDark,
    tertiary = HealioTealDark,
    tertiaryContainer = LightTealTint,
    surfaceTint = HealioTeal,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FBFB),
    surfaceContainer = Color(0xFFF1F6F6),
    surfaceContainerHigh = Color(0xFFEBF2F2),
    surfaceContainerHighest = Color(0xFFE3ECEC),
    background = Color(0xFFF4F7F7),
    surface = Color.White,
    surfaceVariant = Color(0xFFEEF3F3),
    onSurface = Color(0xFF1B2A2A),
    onSurfaceVariant = Color(0xFF5B6B6B),
    outline = Color(0xFFDBE4E4),
    error = DangerRed,
    onError = Color.White,
    errorContainer = LightDangerBg,
    onErrorContainer = DangerRed,
)

private val DarkColors = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = Color(0xFF003736),
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = Color(0xFFB2ECE7),
    secondary = Color(0xFF80CBC4),
    onSecondary = Color(0xFF003736),
    secondaryContainer = Color(0xFF1A3A3A),
    onSecondaryContainer = Color(0xFFCDEEEB),
    tertiary = Color(0xFF80CBC4),
    tertiaryContainer = DarkTealContainer,
    surfaceTint = DarkTealPrimary,
    surfaceContainerLowest = Color(0xFF0B1111),
    surfaceContainerLow = Color(0xFF111919),
    surfaceContainer = Color(0xFF162020),
    surfaceContainerHigh = Color(0xFF1D2929),
    surfaceContainerHighest = Color(0xFF253434),
    background = Color(0xFF0E1515),
    surface = Color(0xFF151F1F),
    surfaceVariant = Color(0xFF1F2C2C),
    onBackground = Color(0xFFE4EEEE),
    onSurface = Color(0xFFE4EEEE),
    onSurfaceVariant = Color(0xFFA4B6B6),
    outline = Color(0xFF2D3E3E),
    error = DarkDangerText,
    onError = Color(0xFF4A0A0D),
    errorContainer = DarkDangerBg,
    onErrorContainer = DarkDangerText,
)

@Composable
fun HealioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors
    CompositionLocalProvider(LocalScrenaColors provides extended) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}

/**
 * Pasangan warna (background, foreground/border) untuk kartu & chip triase yang adaptif Dark Mode.
 * Pada mode terang memakai warna hex dari KB bila tersedia; pada mode gelap memakai palet gelap berkontras tinggi.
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
    val defaultPair = when (code) {
        "T1" -> ext.triageT1Bg to ext.triageT1Fg
        "T2" -> ext.triageT2Bg to ext.triageT2Fg
        else -> ext.triageT3Bg to ext.triageT3Fg
    }
    val bg = kbBgHex?.let { hexColor(it, defaultPair.first) } ?: defaultPair.first
    val fg = kbColorHex?.let { hexColor(it, defaultPair.second) } ?: defaultPair.second
    return bg to fg
}

/** Warna heksadesimal dari basis pengetahuan (#RRGGBB). */
fun hexColor(hex: String?, fallback: Color = HealioTeal): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(fallback)

/** Membatasi lebar konten utama pada layar lebar / tablet / landscape agar tetap nyaman dibaca (UX-04). */
fun Modifier.responsiveContentWidth(): Modifier = this.widthIn(max = 640.dp).fillMaxWidth()
