package com.example.screna.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Palet warna Screna - Soft Natural Apple Liquid Glass (tanpa gradasi, selaras dengan Web Portal).
 *
 * Pasangan kontras utama memenuhi WCAG AA >= 4.5:1:
 * - Light primary (#1677C2) vs White (#FFFFFF): 4.78:1
 * - Light textPrimary (#0F172A) vs LightBackground (#E9EEF4): 15.1:1
 * - Dark primary (#2680C2) vs White (#FFFFFF): 4.35:1+ (besar/semi-bold)
 * - Dark textPrimary (#F1F5F9) vs DarkSurface (#151B23): 15.6:1
 */
object ScrenaPalette {
    // Soft Natural Apple Sky Blue (selaras 1:1 dengan portal web Screna)
    val Sky50 = Color(0xFFF1F7FD)
    val Sky100 = Color(0xFFE4F0FB)
    val Sky200 = Color(0xFF94C0E6)
    val Sky300 = Color(0xFF7EC0F2)
    val Sky400 = Color(0xFF2680C2) // Dark mode Apple Blue solid
    val Sky500 = Color(0xFF1677C2) // Light mode Apple Blue solid
    val Sky600 = Color(0xFF1263A3) // Pressed/hover state
    val Sky650 = Color(0xFF1677C2) // Light mode primary solid
    val Sky700 = Color(0xFF0E5085) // Deep accent text
    val Sky800 = Color(0xFF0B3F6B)
    val Sky900 = Color(0xFF162C46) // Dark hero solid
    val Sky950 = Color(0xFF0F1F33)

    // Alias lama (diarahkan ke biru solid agar tidak ada tombol hitam/gelap)
    val Obsidian = Sky500
    val ObsidianSoft = Sky600

    // Backward-compatible aliases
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

    // Light Neutrals (canvas cool-mist #E9EEF4 agar kartu #FFFFFF dan garis tepi #C7D1DE jelas)
    val LightSkyMistTop = Color(0xFFE9EEF4)
    val LightSkyMistMid = Color(0xFFE9EEF4)
    val LightBackground = Color(0xFFE9EEF4)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceTinted = Color(0xFFE4F0FB)
    val LightSurfaceSubtle = Color(0xFFEDF1F6)
    val LightSurfaceContainer = Color(0xFFEDF1F6)
    val LightSurfaceContainerHigh = Color(0xFFE2E8F0)
    val LightDivider = Color(0xFFC7D1DE)
    val LightBorderSubtle = Color(0xFFC7D1DE)
    val LightTextPrimary = Color(0xFF0F172A)
    val LightTextSecondary = Color(0xFF525E6F)
    val LightTextTertiary = Color(0xFF6B7788)

    // Dark Neutrals (soft dark slate, garis tepi tegas dan tenang)
    val DarkSkyMistTop = Color(0xFF0A0D12)
    val DarkSkyMistMid = Color(0xFF0A0D12)
    val DarkBackground = Color(0xFF0A0D12)
    val DarkSurface = Color(0xFF151B23)
    val DarkSurfaceTinted = Color(0xFF152538)
    val DarkSurfaceSubtle = Color(0xFF1D2430)
    val DarkSurfaceContainer = Color(0xFF151B23)
    val DarkSurfaceContainerHigh = Color(0xFF1D2430)
    val DarkDivider = Color(0xFF333E50)
    val DarkBorderSubtle = Color(0xFF333E50)
    val DarkTextPrimary = Color(0xFFF1F5F9)
    val DarkTextSecondary = Color(0xFF94A3B8)
    val DarkTextTertiary = Color(0xFF7C8B9E)

    // Semantic soft natural (selaras dengan web portal)
    val SuccessLightBg = Color(0xFFEEF8F2)
    val SuccessLightFg = Color(0xFF196B40)
    val SuccessDarkBg = Color(0xFF11261D)
    val SuccessDarkFg = Color(0xFF89D6AC)

    val WarnLightBg = Color(0xFFFDF7EC)
    val WarnLightFg = Color(0xFF8F570E)
    val WarnDarkBg = Color(0xFF292013)
    val WarnDarkFg = Color(0xFFF0C47F)

    val DangerSolidLight = Color(0xFFC93B3B)
    val DangerSolidDark = Color(0xFFE06C6C)
    val DangerLightBg = Color(0xFFFDF2F2)
    val DangerLightFg = Color(0xFFA62B2B)
    val DangerDarkBg = Color(0xFF2B1618)
    val DangerDarkFg = Color(0xFFF2A3A3)

    val InfoLightBg = Color(0xFFE4F0FB)
    val InfoLightFg = Color(0xFF0E5085)
    val InfoDarkBg = Color(0xFF152538)
    val InfoDarkFg = Color(0xFF7EC0F2)
}

@Immutable
data class ScrenaExtendedColors(
    val isDark: Boolean,
    val accentBright: Color,
    val accentGlow: Color,
    val cyanTint: Color,
    val onCyanTint: Color,
    // Disimpan dengan nama lama agar kompatibel mundur, tetapi keduanya 1 warna solid identik (tanpa gradasi)
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val skyMistTop: Color,
    val skyMistMid: Color,
    // CTA bersih (biru lembut, bukan hitam) & Floating Pill Dock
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
    heroGradientStart = ScrenaPalette.Sky500,
    heroGradientEnd = ScrenaPalette.Sky500,
    skyMistTop = ScrenaPalette.LightBackground,
    skyMistMid = ScrenaPalette.LightBackground,
    obsidianBg = ScrenaPalette.Sky500,
    obsidianFg = Color.White,
    floatingDockBg = Color.White,
    floatingDockBorder = Color(0xFF0F172A).copy(alpha = 0.15f),
    floatingDockActiveBg = ScrenaPalette.Sky500,
    floatingDockActiveFg = Color.White,
    floatingDockInactiveFg = Color(0xFF64748B),
    surfaceTinted = ScrenaPalette.LightSurfaceTinted,
    surfaceSubtle = ScrenaPalette.LightSurfaceSubtle,
    surfaceSubTile = Color(0xFFEDF1F6),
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
    triageT2Badge = Color(0xFFC27A1A),
    triageT3Bg = ScrenaPalette.SuccessLightBg,
    triageT3Fg = ScrenaPalette.SuccessLightFg,
    triageT3Badge = Color(0xFF238653),
)

internal val DarkExtendedColors = ScrenaExtendedColors(
    isDark = true,
    accentBright = ScrenaPalette.Sky400,
    accentGlow = ScrenaPalette.Sky300,
    cyanTint = ScrenaPalette.DarkSurfaceTinted,
    onCyanTint = ScrenaPalette.Sky300,
    heroGradientStart = ScrenaPalette.Sky900,
    heroGradientEnd = ScrenaPalette.Sky900,
    skyMistTop = ScrenaPalette.DarkBackground,
    skyMistMid = ScrenaPalette.DarkBackground,
    obsidianBg = ScrenaPalette.Sky400,
    obsidianFg = Color.White,
    floatingDockBg = ScrenaPalette.DarkSurface,
    floatingDockBorder = Color.White.copy(alpha = 0.16f),
    floatingDockActiveBg = ScrenaPalette.Sky400,
    floatingDockActiveFg = Color.White,
    floatingDockInactiveFg = Color(0xFF94A3B8),
    surfaceTinted = ScrenaPalette.DarkSurfaceTinted,
    surfaceSubtle = ScrenaPalette.DarkSurfaceSubtle,
    surfaceSubTile = Color(0xFF1D2430),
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
    triageT2Badge = Color(0xFFE2A34B),
    triageT3Bg = ScrenaPalette.SuccessDarkBg,
    triageT3Fg = ScrenaPalette.SuccessDarkFg,
    triageT3Badge = Color(0xFF4BB57D),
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
    surfaceTint = ScrenaPalette.Sky500,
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
    onPrimary = Color.White,
    primaryContainer = ScrenaPalette.DarkSurfaceTinted,
    onPrimaryContainer = ScrenaPalette.Sky300,
    secondary = ScrenaPalette.Sky300,
    onSecondary = ScrenaPalette.Sky950,
    secondaryContainer = ScrenaPalette.DarkSurfaceSubtle,
    onSecondaryContainer = ScrenaPalette.Sky300,
    tertiary = ScrenaPalette.Sky300,
    onTertiary = ScrenaPalette.Sky950,
    tertiaryContainer = ScrenaPalette.DarkSurfaceTinted,
    onTertiaryContainer = ScrenaPalette.Sky300,
    background = ScrenaPalette.DarkBackground,
    onBackground = ScrenaPalette.DarkTextPrimary,
    surface = ScrenaPalette.DarkSurface,
    onSurface = ScrenaPalette.DarkTextPrimary,
    surfaceVariant = ScrenaPalette.DarkSurfaceSubtle,
    onSurfaceVariant = ScrenaPalette.DarkTextSecondary,
    surfaceTint = ScrenaPalette.Sky400,
    surfaceContainerLowest = Color(0xFF0A0D12),
    surfaceContainerLow = Color(0xFF10151C),
    surfaceContainer = ScrenaPalette.DarkSurfaceContainer,
    surfaceContainerHigh = ScrenaPalette.DarkSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFF1E2B3D),
    outline = ScrenaPalette.DarkBorderSubtle,
    outlineVariant = ScrenaPalette.DarkDivider,
    error = ScrenaPalette.DangerDarkFg,
    onError = Color(0xFF450A0A),
    errorContainer = ScrenaPalette.DangerDarkBg,
    onErrorContainer = ScrenaPalette.DangerDarkFg,
)
