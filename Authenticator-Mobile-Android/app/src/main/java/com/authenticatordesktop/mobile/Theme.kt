package com.authenticatordesktop.mobile

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppThemeMode(val value: String, val label: String) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "浅色"),
    DARK("dark", "深色");

    companion object {
        fun fromValue(value: String?): AppThemeMode =
            entries.firstOrNull { it.value == value } ?: SYSTEM
    }
}

// Legacy tokens preserved for compatibility
val AccentBlue = Color(0xFF2684F2)
val FreshGreen = Color(0xFF0E9A73)
val WarmOrange = Color(0xFFEA7A1F)
val SoftPurple = Color(0xFF7657D8)
val WindowBackground = Color(0xFFF3F7FC)
val GlassSurface = Color(0xFFFFFFFF)
val GlassMuted = Color(0xFFEEF4FA)
val GlassBorder = Color(0xFFE1EAF4)
val TextPrimary = Color(0xFF162238)
val TextMuted = Color(0xFF64748B)

@Immutable
data class ExtendedColors(
    val isDark: Boolean,
    val canvas: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val mutedSurface: Color,
    val mutedText: Color,
    val accent: Color,
    val accentContainer: Color,
    val emerald: Color,
    val emeraldContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val purple: Color,
    val purpleContainer: Color,
    val noteBg: Color,
    val noteText: Color,
    val topBarBg: Color,
    val navBarBg: Color,
)

private val LightExtended = ExtendedColors(
    isDark = false,
    canvas = Color(0xFFF3F7FC),
    cardSurface = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE2EBF3),
    mutedSurface = Color(0xFFEDF3FA),
    mutedText = Color(0xFF64748B),
    accent = Color(0xFF2684F2),
    accentContainer = Color(0xFFE8F2FF),
    emerald = Color(0xFF0E9A73),
    emeraldContainer = Color(0xFFE7F9F1),
    warning = Color(0xFFEA7A1F),
    warningContainer = Color(0xFFFFF4E6),
    purple = Color(0xFF7657D8),
    purpleContainer = Color(0xFFF1ECFF),
    noteBg = Color(0xFFF1F5FA),
    noteText = Color(0xFF475569),
    topBarBg = Color(0xFFF3F7FC),
    navBarBg = Color(0xFFFFFFFF),
)

private val DarkExtended = ExtendedColors(
    isDark = true,
    canvas = Color(0xFF0B1220),
    cardSurface = Color(0xFF152136),
    cardBorder = Color(0xFF23324A),
    mutedSurface = Color(0xFF1B2942),
    mutedText = Color(0xFF8FA3C1),
    accent = Color(0xFF4DA3FF),
    accentContainer = Color(0xFF1A3354),
    emerald = Color(0xFF2DD4A8),
    emeraldContainer = Color(0xFF133834),
    warning = Color(0xFFF59E0B),
    warningContainer = Color(0xFF3A2A12),
    purple = Color(0xFFA78BFA),
    purpleContainer = Color(0xFF2A224B),
    noteBg = Color(0xFF1C2C46),
    noteText = Color(0xFFB4C6E0),
    topBarBg = Color(0xFF0B1220),
    navBarBg = Color(0xFF111B2D),
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtended }

private val LightColors = lightColorScheme(
    primary = Color(0xFF2684F2),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F0FF),
    onPrimaryContainer = Color(0xFF144A99),
    secondary = Color(0xFF0E9A73),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F8F1),
    onSecondaryContainer = Color(0xFF095C44),
    tertiary = Color(0xFF7657D8),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF1ECFF),
    onTertiaryContainer = Color(0xFF482B9E),
    background = Color(0xFFF3F7FC),
    onBackground = Color(0xFF162238),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF162238),
    surfaceVariant = Color(0xFFEEF4FA),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFDCE6F2),
    outlineVariant = Color(0xFFE6EEF6),
    error = Color(0xFFDC3545),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DA3FF),
    onPrimary = Color(0xFF061B36),
    primaryContainer = Color(0xFF1A3354),
    onPrimaryContainer = Color(0xFFAED4FF),
    secondary = Color(0xFF2DD4A8),
    onSecondary = Color(0xFF052B22),
    secondaryContainer = Color(0xFF133834),
    onSecondaryContainer = Color(0xFF9DF2D9),
    tertiary = Color(0xFFA78BFA),
    onTertiary = Color(0xFF1D0E47),
    tertiaryContainer = Color(0xFF2A224B),
    onTertiaryContainer = Color(0xFFDDD2FE),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFEDF4FF),
    surface = Color(0xFF152136),
    onSurface = Color(0xFFEDF4FF),
    surfaceVariant = Color(0xFF1B2942),
    onSurfaceVariant = Color(0xFF8FA3C1),
    outline = Color(0xFF2B3E5C),
    outlineVariant = Color(0xFF22324A),
    error = Color(0xFFF87171),
)

@Composable
fun AuthenticatorTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val colors = if (dark) DarkColors else LightColors
    val extended = if (dark) DarkExtended else LightExtended
    CompositionLocalProvider(LocalExtendedColors provides extended) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
