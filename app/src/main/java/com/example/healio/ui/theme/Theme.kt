package com.example.healio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val HealioTeal = Color(0xFF0E7C7B)
val HealioTealDark = Color(0xFF095453)
val HealioTealLight = Color(0xFFE7F4F4)
val DangerRed = Color(0xFFC62828)
val DangerBg = Color(0xFFFDECEA)
val WarnBg = Color(0xFFFFF4E0)
val WarnText = Color(0xFF7A4A00)

private val Colors = lightColorScheme(
    primary = HealioTeal,
    onPrimary = Color.White,
    primaryContainer = HealioTealLight,
    onPrimaryContainer = HealioTealDark,
    secondary = HealioTealDark,
    onSecondary = Color.White,
    secondaryContainer = HealioTealLight,
    onSecondaryContainer = HealioTealDark,
    tertiary = HealioTealDark,
    tertiaryContainer = HealioTealLight,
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
    errorContainer = DangerBg,
)

@Composable
fun HealioTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}

/** Warna heksadesimal dari basis pengetahuan (#RRGGBB). */
fun hexColor(hex: String?, fallback: Color = HealioTeal): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(fallback)
