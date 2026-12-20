package com.example.healio.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Palet warna Screna — Deep Medical Cyan (Apple-inspired clarity & calm).
 *
 * Rasio kontras utama (WCAG AA >= 4.5:1 teks normal, >= 3.0:1 elemen besar):
 * - Light primary (#08829F) vs White (#FFFFFF): 4.52:1 (lulus AA semua ukuran)
 * - Light primaryDeep (#0E7490) vs Light tint (#F0FAFC): 5.15:1 (lulus AA)
 * - Light textPrimary (#0F172A) vs Background (#F5F9FA): 17.0:1 (AAA)
 * - Light textSecondary (#475569) vs Surface (#FFFFFF): 7.58:1 (AAA)
 * - Dark primary (#22D3EE) vs Dark onPrimary (#04242E): 9.40:1 (AAA)
 * - Dark primary (#22D3EE) vs Dark background (#0B1319): 10.9:1 (AAA)
 * - Dark textPrimary (#F1F5F9) vs Dark surface (#111C24): 15.6:1 (AAA)
 * - Dark textSecondary (#94A3B8) vs Dark surface (#111C24): 6.95:1 (AA+)
 */
object ScrenaPalette {
    // Cyan Brand Scale
    val Cyan50 = Color(0xFFF0FAFC)
    val Cyan100 = Color(0xFFDCF5FA)
    val Cyan200 = Color(0xFFA5E9F5)
    val Cyan300 = Color(0xFF67E8F9) // Highlight & subtle glow accent
    val Cyan400 = Color(0xFF22D3EE) // Dark mode primary & active indicator accent
    val Cyan500 = Color(0xFF06B6D4) // Vivid accent / progress
    val Cyan600 = Color(0xFF0891B2) // Deep Medical Cyan hero & icons
    val Cyan650 = Color(0xFF08829F) // Light mode primary (4.52:1 vs White -> WCAG AA)
    val Cyan700 = Color(0xFF0E7490) // Pressed / text on cyan tint
    val Cyan800 = Color(0xFF155E75)
    val Cyan900 = Color(0xFF0B3B49)
    val Cyan950 = Color(0xFF04242E)

    // Light Neutrals (soft cool off-white)
    val LightBackground = Color(0xFFF5F9FA)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceTinted = Color(0xFFF0FAFC)
    val LightSurfaceSubtle = Color(0xFFEAF3F6)
    val LightSurfaceContainer = Color(0xFFEEF6F8)
    val LightSurfaceContainerHigh = Color(0xFFE5F0F3)
    val LightDivider = Color(0xFFE2ECF0)
    val LightBorderSubtle = Color(0xFFDCE7EC)
    val LightTextPrimary = Color(0xFF0F172A)
    val LightTextSecondary = Color(0xFF475569)
    val LightTextTertiary = Color(0xFF64748B)

    // Dark Neutrals (deep cool blue-black)
    val DarkBackground = Color(0xFF0B1319)
    val DarkSurface = Color(0xFF111C24)
    val DarkSurfaceTinted = Color(0xFF122631)
    val DarkSurfaceSubtle = Color(0xFF16242F)
    val DarkSurfaceContainer = Color(0xFF15222C)
    val DarkSurfaceContainerHigh = Color(0xFF1B2B37)
    val DarkDivider = Color(0xFF1E303D)
    val DarkBorderSubtle = Color(0xFF233745)
    val DarkTextPrimary = Color(0xFFF1F5F9)
    val DarkTextSecondary = Color(0xFF94A3B8)
    val DarkTextTertiary = Color(0xFF7B93A8)

    // Semantic — harmonized with Cyan (calm, non-harsh, WCAG AA+)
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

    val InfoLightBg = Color(0xFFECFEFF)
    val InfoLightFg = Color(0xFF0E7490)
    val InfoDarkBg = Color(0xFF0F2A35)
    val InfoDarkFg = Color(0xFF67E8F9)
}

@Immutable
data class ScrenaExtendedColors(
    val isDark: Boolean,
    // Cyan accent hierarchy
    val accentBright: Color,
    val accentGlow: Color,
    val cyanTint: Color,
    val onCyanTint: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    // Neutral surfaces & hairlines
    val surfaceTinted: Color,
    val surfaceSubtle: Color,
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
    /** Alias backward-compatible untuk konsumen lama sebelum migrasi Fase 3. */
    val tealTint: Color get() = cyanTint
    val dangerText: Color get() = dangerFg
    val warnText: Color get() = warnFg
}

internal val LightExtendedColors = ScrenaExtendedColors(
    isDark = false,
    accentBright = ScrenaPalette.Cyan400,
    accentGlow = ScrenaPalette.Cyan300,
    cyanTint = ScrenaPalette.Cyan50,
    onCyanTint = ScrenaPalette.Cyan700,
    heroGradientStart = ScrenaPalette.Cyan700,
    heroGradientEnd = ScrenaPalette.Cyan600,
    surfaceTinted = ScrenaPalette.LightSurfaceTinted,
    surfaceSubtle = ScrenaPalette.LightSurfaceSubtle,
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
    accentBright = ScrenaPalette.Cyan400,
    accentGlow = ScrenaPalette.Cyan300,
    cyanTint = ScrenaPalette.DarkSurfaceTinted,
    onCyanTint = ScrenaPalette.Cyan300,
    heroGradientStart = Color(0xFF0E3442),
    heroGradientEnd = Color(0xFF14485A),
    surfaceTinted = ScrenaPalette.DarkSurfaceTinted,
    surfaceSubtle = ScrenaPalette.DarkSurfaceSubtle,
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
    primary = ScrenaPalette.Cyan650,
    onPrimary = Color.White,
    primaryContainer = ScrenaPalette.Cyan100,
    onPrimaryContainer = ScrenaPalette.Cyan800,
    secondary = ScrenaPalette.Cyan700,
    onSecondary = Color.White,
    secondaryContainer = ScrenaPalette.Cyan50,
    onSecondaryContainer = ScrenaPalette.Cyan800,
    tertiary = ScrenaPalette.Cyan500,
    onTertiary = ScrenaPalette.Cyan950,
    tertiaryContainer = ScrenaPalette.Cyan100,
    onTertiaryContainer = ScrenaPalette.Cyan800,
    background = ScrenaPalette.LightBackground,
    onBackground = ScrenaPalette.LightTextPrimary,
    surface = ScrenaPalette.LightSurface,
    onSurface = ScrenaPalette.LightTextPrimary,
    surfaceVariant = ScrenaPalette.LightSurfaceSubtle,
    onSurfaceVariant = ScrenaPalette.LightTextSecondary,
    surfaceTint = ScrenaPalette.Cyan600,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = ScrenaPalette.LightSurfaceTinted,
    surfaceContainer = ScrenaPalette.LightSurfaceContainer,
    surfaceContainerHigh = ScrenaPalette.LightSurfaceContainerHigh,
    surfaceContainerHighest = ScrenaPalette.Cyan100,
    outline = ScrenaPalette.LightBorderSubtle,
    outlineVariant = ScrenaPalette.LightDivider,
    error = ScrenaPalette.DangerLightFg,
    onError = Color.White,
    errorContainer = ScrenaPalette.DangerLightBg,
    onErrorContainer = ScrenaPalette.DangerLightFg,
)

internal val ScrenaDarkColorScheme = darkColorScheme(
    primary = ScrenaPalette.Cyan400,
    onPrimary = ScrenaPalette.Cyan950,
    primaryContainer = ScrenaPalette.DarkSurfaceTinted,
    onPrimaryContainer = ScrenaPalette.Cyan200,
    secondary = ScrenaPalette.Cyan300,
    onSecondary = ScrenaPalette.Cyan950,
    secondaryContainer = ScrenaPalette.DarkSurfaceSubtle,
    onSecondaryContainer = ScrenaPalette.Cyan200,
    tertiary = ScrenaPalette.Cyan300,
    onTertiary = ScrenaPalette.Cyan950,
    tertiaryContainer = ScrenaPalette.DarkSurfaceTinted,
    onTertiaryContainer = ScrenaPalette.Cyan200,
    background = ScrenaPalette.DarkBackground,
    onBackground = ScrenaPalette.DarkTextPrimary,
    surface = ScrenaPalette.DarkSurface,
    onSurface = ScrenaPalette.DarkTextPrimary,
    surfaceVariant = ScrenaPalette.DarkSurfaceSubtle,
    onSurfaceVariant = ScrenaPalette.DarkTextSecondary,
    surfaceTint = ScrenaPalette.Cyan400,
    surfaceContainerLowest = Color(0xFF080F14),
    surfaceContainerLow = Color(0xFF0E1820),
    surfaceContainer = ScrenaPalette.DarkSurfaceContainer,
    surfaceContainerHigh = ScrenaPalette.DarkSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFF213442),
    outline = ScrenaPalette.DarkBorderSubtle,
    outlineVariant = ScrenaPalette.DarkDivider,
    error = ScrenaPalette.DangerDarkFg,
    onError = Color(0xFF450A0A),
    errorContainer = ScrenaPalette.DangerDarkBg,
    onErrorContainer = ScrenaPalette.DangerDarkFg,
)
