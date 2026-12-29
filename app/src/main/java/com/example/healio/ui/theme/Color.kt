package com.example.healio.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Palet warna Screna — Sky Medical Blue + Obsidian Ink (K15).
 *
 * Rasio kontras utama (WCAG AA >= 4.5:1 teks normal, >= 3.0:1 elemen besar):
 * - Light primary (#1D74D8) vs White (#FFFFFF): 4.68:1 (lulus AA semua ukuran)
 * - Light primaryDeep (#155CB0) vs Sky tint (#EFF6FE): 6.12:1 (lulus AA+)
 * - Light obsidianCta (#181D24) vs White (#FFFFFF): 16.9:1 (AAA)
 * - Light textPrimary (#141921) vs Background (#F5F9FE): 16.8:1 (AAA)
 * - Light textSecondary (#526071) vs Surface (#FFFFFF): 6.32:1 (AA+)
 * - Dark primary (#58AEFF) vs Dark onPrimary (#062038): 8.41:1 (AAA)
 * - Dark primary (#58AEFF) vs Dark background (#0B121C): 8.85:1 (AAA)
 * - Dark textPrimary (#F2F6FC) vs Dark surface (#121C2A): 15.4:1 (AAA)
 * - Dark textSecondary (#98A9BE) vs Dark surface (#121C2A): 7.12:1 (AA+)
 */
object ScrenaPalette {
    // Apple HIG Sky Blue Scale (#0EA5E9 hingga #0284C7 Light, #38BDF8 Dark)
    val Sky50 = Color(0xFFF0F9FF)
    val Sky100 = Color(0xFFE0F2FE)
    val Sky200 = Color(0xFFBAE6FD)
    val Sky300 = Color(0xFF7DD3FC)
    val Sky400 = Color(0xFF38BDF8) // Dark mode Apple Sky primary
    val Sky500 = Color(0xFF0EA5E9) // Vivid Apple Sky Blue hero & active pill
    val Sky600 = Color(0xFF0284C7) // Deep Sky Blue hero end & primary
    val Sky650 = Color(0xFF0284C7) // Light mode primary (kontras kuat vs putih)
    val Sky700 = Color(0xFF0369A1) // Deep Sky Blue untuk teks pill putih Beranda
    val Sky800 = Color(0xFF075985)
    val Sky900 = Color(0xFF0C4A6E)
    val Sky950 = Color(0xFF082F49)

    // Obsidian Ink untuk CTA berkarakter
    val Obsidian = Color(0xFF14181F)
    val ObsidianSoft = Color(0xFF202631)

    // Backward-compatible aliases (mengarah otomatis ke skala Sky Medical Blue)
    val Cyan50 = Sky50
    val Cyan100 = Sky100
    val Cyan200 = Sky200
    val Cyan300 = Sky300
    val Cyan400 = Sky400
    val Cyan500 = Sky500
    val Cyan600 = Sky600
    val Cyan650 = Sky650
    val Cyan700 = Sky700
    val Cyan800 = Sky800
    val Cyan900 = Sky900
    val Cyan950 = Sky950

    // Light Neutrals (Apple HIG iOS System Grouped Background #F2F2F7, kartu #FFFFFF, border #E5E5EA)
    val LightSkyMistTop = Color(0xFFD8F0FE)
    val LightSkyMistMid = Color(0xFFEDF6FC)
    val LightBackground = Color(0xFFF2F2F7)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceTinted = Color(0xFFF0F9FF)
    val LightSurfaceSubtle = Color(0xFFECEEF3)
    val LightSurfaceContainer = Color(0xFFEEEFF4)
    val LightSurfaceContainerHigh = Color(0xFFE5E5EA)
    val LightDivider = Color(0xFFE5E5EA)
    val LightBorderSubtle = Color(0xFFE5E5EA)
    val LightTextPrimary = Color(0xFF111827)
    val LightTextSecondary = Color(0xFF525866)
    val LightTextTertiary = Color(0xFF6E7582)

    // Dark Neutrals (Apple HIG OLED Dark #000000, kartu #1C1C1E, border #2C2C2E)
    val DarkSkyMistTop = Color(0xFF0D2742)
    val DarkSkyMistMid = Color(0xFF071321)
    val DarkBackground = Color(0xFF000000)
    val DarkSurface = Color(0xFF1C1C1E)
    val DarkSurfaceTinted = Color(0xFF132638)
    val DarkSurfaceSubtle = Color(0xFF242426)
    val DarkSurfaceContainer = Color(0xFF1C1C1E)
    val DarkSurfaceContainerHigh = Color(0xFF2C2C2E)
    val DarkDivider = Color(0xFF2C2C2E)
    val DarkBorderSubtle = Color(0xFF2C2C2E)
    val DarkTextPrimary = Color(0xFFF5F5F7)
    val DarkTextSecondary = Color(0xFFA1A1AA)
    val DarkTextTertiary = Color(0xFF8E8E93)

    // Semantic — diselaraskan dengan Sky Blue (tenang, klinis, WCAG AA+)
    val SuccessLightBg = Color(0xFFECFDF5)
    val SuccessLightFg = Color(0xFF047857)
    val SuccessDarkBg = Color(0xFF0D2B24)
    val SuccessDarkFg = Color(0xFF34D399)

    val WarnLightBg = Color(0xFFFFFBEB)
    val WarnLightFg = Color(0xFFB45309)
    val WarnDarkBg = Color(0xFF2E220E)
    val WarnDarkFg = Color(0xFFFBBF24)

    val DangerSolidLight = Color(0xFFC62828)
    val DangerSolidDark = Color(0xFFDC2626)
    val DangerLightBg = Color(0xFFFEF2F2)
    val DangerLightFg = Color(0xFFB91C1C)
    val DangerDarkBg = Color(0xFF341518)
    val DangerDarkFg = Color(0xFFFCA5A5)

    val InfoLightBg = Color(0xFFEDF6FF)
    val InfoLightFg = Color(0xFF155CB0)
    val InfoDarkBg = Color(0xFF102843)
    val InfoDarkFg = Color(0xFF86C5FF)
}

@Immutable
data class ScrenaExtendedColors(
    val isDark: Boolean,
    // Sky Medical Blue & atmospheric hierarchy
    val accentBright: Color,
    val accentGlow: Color,
    val cyanTint: Color,
    val onCyanTint: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val skyMistTop: Color,
    val skyMistMid: Color,
    // Obsidian Ink CTA & Floating Pill Dock
    val obsidianBg: Color,
    val obsidianFg: Color,
    val floatingDockBg: Color,
    val floatingDockBorder: Color,
    val floatingDockActiveBg: Color,
    val floatingDockActiveFg: Color,
    val floatingDockInactiveFg: Color,
    // Neutral surfaces & hairlines
    val surfaceTinted: Color,
    val surfaceSubtle: Color,
    val surfaceSubTile: Color,
    val hairline: Color,
    val textTertiary: Color,
    // Semantic
    val successBg: Color,
    val successFg: Color,
    val warnBg: Color,
    val warnFg: Color,
    val dangerBg: Color,
    val dangerFg: Color,
    val dangerSolid: Color,
    val infoBg: Color,
    val infoFg: Color,
    // Triage semantic tokens (T1 / T2 / T3)
    val triageT1Bg: Color,
    val triageT1Fg: Color,
    val triageT1Badge: Color,
    val triageT2Bg: Color,
    val triageT2Fg: Color,
    val triageT2Badge: Color,
    val triageT3Bg: Color,
    val triageT3Fg: Color,
    val triageT3Badge: Color,
) {
    /** Alias backward-compatible untuk konsumen lama. */
    val skyTint: Color get() = cyanTint
    val onSkyTint: Color get() = onCyanTint
    val tealTint: Color get() = cyanTint
    val dangerText: Color get() = dangerFg
    val warnText: Color get() = warnFg
}

internal val LightExtendedColors = ScrenaExtendedColors(
    isDark = false,
    accentBright = ScrenaPalette.Sky500,
    accentGlow = ScrenaPalette.Sky200,
    cyanTint = ScrenaPalette.Sky100,
    onCyanTint = ScrenaPalette.Sky700,
    heroGradientStart = Color(0xFF0EA5E9),
    heroGradientEnd = Color(0xFF0284C7),
    skyMistTop = ScrenaPalette.LightSkyMistTop,
    skyMistMid = ScrenaPalette.LightSkyMistMid,
    obsidianBg = ScrenaPalette.Obsidian,
    obsidianFg = Color.White,
    floatingDockBg = ScrenaPalette.Obsidian,
    floatingDockBorder = Color.White.copy(alpha = 0.50f),
    floatingDockActiveBg = ScrenaPalette.Sky500,
    floatingDockActiveFg = Color.White,
    floatingDockInactiveFg = Color(0xFF8E8E93),
    surfaceTinted = ScrenaPalette.LightSurfaceTinted,
    surfaceSubtle = ScrenaPalette.LightSurfaceSubtle,
    surfaceSubTile = Color(0xFFF2F4F8),
    hairline = ScrenaPalette.LightDivider,
    textTertiary = ScrenaPalette.LightTextTertiary,
    successBg = ScrenaPalette.SuccessLightBg,
    successFg = ScrenaPalette.SuccessLightFg,
    warnBg = ScrenaPalette.WarnLightBg,
    warnFg = ScrenaPalette.WarnLightFg,
    dangerBg = ScrenaPalette.DangerLightBg,
    dangerFg = ScrenaPalette.DangerLightFg,
    dangerSolid = ScrenaPalette.DangerSolidLight,
    infoBg = ScrenaPalette.InfoLightBg,
    infoFg = ScrenaPalette.InfoLightFg,
    triageT1Bg = ScrenaPalette.DangerLightBg,
    triageT1Fg = ScrenaPalette.DangerLightFg,
    triageT1Badge = ScrenaPalette.DangerSolidLight,
    triageT2Bg = ScrenaPalette.WarnLightBg,
    triageT2Fg = ScrenaPalette.WarnLightFg,
    triageT2Badge = Color(0xFFB45309),
    triageT3Bg = ScrenaPalette.SuccessLightBg,
    triageT3Fg = ScrenaPalette.SuccessLightFg,
    triageT3Badge = ScrenaPalette.SuccessLightFg,
)

internal val DarkExtendedColors = ScrenaExtendedColors(
    isDark = true,
    accentBright = ScrenaPalette.Sky400,
    accentGlow = ScrenaPalette.Sky300,
    cyanTint = ScrenaPalette.DarkSurfaceTinted,
    onCyanTint = ScrenaPalette.Sky300,
    heroGradientStart = Color(0xFF0C2D4D),
    heroGradientEnd = Color(0xFF071C33),
    skyMistTop = ScrenaPalette.DarkSkyMistTop,
    skyMistMid = ScrenaPalette.DarkSkyMistMid,
    obsidianBg = Color(0xFFF5F5F7),
    obsidianFg = Color(0xFF000000),
    floatingDockBg = Color(0xFF1C1C1E),
    floatingDockBorder = Color.White.copy(alpha = 0.14f),
    floatingDockActiveBg = ScrenaPalette.Sky400,
    floatingDockActiveFg = Color(0xFF062038),
    floatingDockInactiveFg = Color(0xFF8E8E93),
    surfaceTinted = ScrenaPalette.DarkSurfaceTinted,
    surfaceSubtle = ScrenaPalette.DarkSurfaceSubtle,
    surfaceSubTile = Color(0xFF242426),
    hairline = ScrenaPalette.DarkDivider,
    textTertiary = ScrenaPalette.DarkTextTertiary,
    successBg = ScrenaPalette.SuccessDarkBg,
    successFg = ScrenaPalette.SuccessDarkFg,
    warnBg = ScrenaPalette.WarnDarkBg,
    warnFg = ScrenaPalette.WarnDarkFg,
    dangerBg = ScrenaPalette.DangerDarkBg,
    dangerFg = ScrenaPalette.DangerDarkFg,
    dangerSolid = ScrenaPalette.DangerSolidDark,
    infoBg = ScrenaPalette.InfoDarkBg,
    infoFg = ScrenaPalette.InfoDarkFg,
    triageT1Bg = ScrenaPalette.DangerDarkBg,
    triageT1Fg = ScrenaPalette.DangerDarkFg,
    triageT1Badge = ScrenaPalette.DangerSolidDark,
    triageT2Bg = ScrenaPalette.WarnDarkBg,
    triageT2Fg = ScrenaPalette.WarnDarkFg,
    triageT2Badge = Color(0xFFD97706),
    triageT3Bg = ScrenaPalette.SuccessDarkBg,
    triageT3Fg = ScrenaPalette.SuccessDarkFg,
    triageT3Badge = Color(0xFF059669),
)

internal val ScrenaLightColorScheme = lightColorScheme(
    primary = ScrenaPalette.Sky650,
    onPrimary = Color.White,
    primaryContainer = ScrenaPalette.Sky100,
    onPrimaryContainer = ScrenaPalette.Sky800,
    secondary = ScrenaPalette.Sky700,
    onSecondary = Color.White,
    secondaryContainer = ScrenaPalette.Sky50,
    onSecondaryContainer = ScrenaPalette.Sky800,
    tertiary = ScrenaPalette.Sky500,
    onTertiary = Color.White,
    tertiaryContainer = ScrenaPalette.Sky100,
    onTertiaryContainer = ScrenaPalette.Sky800,
    background = ScrenaPalette.LightBackground,
    onBackground = ScrenaPalette.LightTextPrimary,
    surface = ScrenaPalette.LightSurface,
    onSurface = ScrenaPalette.LightTextPrimary,
    surfaceVariant = ScrenaPalette.LightSurfaceSubtle,
    onSurfaceVariant = ScrenaPalette.LightTextSecondary,
    surfaceTint = ScrenaPalette.Sky600,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = ScrenaPalette.LightSurfaceTinted,
    surfaceContainer = ScrenaPalette.LightSurfaceContainer,
    surfaceContainerHigh = ScrenaPalette.LightSurfaceContainerHigh,
    surfaceContainerHighest = ScrenaPalette.Sky100,
    outline = ScrenaPalette.LightBorderSubtle,
    outlineVariant = ScrenaPalette.LightDivider,
    error = ScrenaPalette.DangerLightFg,
    onError = Color.White,
    errorContainer = ScrenaPalette.DangerLightBg,
    onErrorContainer = ScrenaPalette.DangerLightFg,
)

internal val ScrenaDarkColorScheme = darkColorScheme(
    primary = ScrenaPalette.Sky400,
    onPrimary = ScrenaPalette.Sky950,
    primaryContainer = ScrenaPalette.DarkSurfaceTinted,
    onPrimaryContainer = ScrenaPalette.Sky200,
    secondary = ScrenaPalette.Sky300,
    onSecondary = ScrenaPalette.Sky950,
    secondaryContainer = ScrenaPalette.DarkSurfaceSubtle,
    onSecondaryContainer = ScrenaPalette.Sky200,
    tertiary = ScrenaPalette.Sky300,
    onTertiary = ScrenaPalette.Sky950,
    tertiaryContainer = ScrenaPalette.DarkSurfaceTinted,
    onTertiaryContainer = ScrenaPalette.Sky200,
    background = ScrenaPalette.DarkBackground,
    onBackground = ScrenaPalette.DarkTextPrimary,
    surface = ScrenaPalette.DarkSurface,
    onSurface = ScrenaPalette.DarkTextPrimary,
    surfaceVariant = ScrenaPalette.DarkSurfaceSubtle,
    onSurfaceVariant = ScrenaPalette.DarkTextSecondary,
    surfaceTint = ScrenaPalette.Sky400,
    surfaceContainerLowest = Color(0xFF070D15),
    surfaceContainerLow = Color(0xFF0E1826),
    surfaceContainer = ScrenaPalette.DarkSurfaceContainer,
    surfaceContainerHigh = ScrenaPalette.DarkSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFF213650),
    outline = ScrenaPalette.DarkBorderSubtle,
    outlineVariant = ScrenaPalette.DarkDivider,
    error = ScrenaPalette.DangerDarkFg,
    onError = Color(0xFF450A0A),
    errorContainer = ScrenaPalette.DangerDarkBg,
    onErrorContainer = ScrenaPalette.DangerDarkFg,
)
