package com.kvdownload.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.kvdownload.app.ui.adaptive.findActivity

object AstryxTokens {
    // Light Mode (Apple HIG grouped neutral paper + restrained signature indigo accent)
    val LightBody = Color(0xFFF2F2F7)
    val LightSurface = Color(0xFFFFFFFF)
    val LightCard = Color(0xFFFFFFFF)
    val LightElevated = Color(0xFFFFFFFF)
    val LightMuted = Color(0xFFE5E5EA)
    val LightPopover = Color(0xFFECECF0)
    val LightNavBar = Color(0xFFF8F8FA)
    val LightBorderSubtle = Color(0xFFE2E2E7)
    val LightBorderStrong = Color(0xFFC7C7CC)
    val LightTextPrimary = Color(0xFF1C1C1E)
    val LightTextSecondary = Color(0xFF52525B)
    val LightTextMuted = Color(0xFF636366)
    val LightAccent = Color(0xFF4F46E5)
    val LightAccentEnd = Color(0xFF4338CA)
    val LightAccentContainer = Color(0xFFEEF0FF)
    val LightTextAccent = Color(0xFF4338CA)
    val LightSuccess = Color(0xFF1E7E34)
    val LightWarning = Color(0xFFB25000)
    val LightError = Color(0xFFD70015)
    val LightInfo = Color(0xFF0062E3)

    // Dark Mode (Apple HIG grouped obsidian canvas + calibrated foreground contrast)
    val DarkBody = Color(0xFF000000)
    val DarkSurface = Color(0xFF1C1C1E)
    val DarkCard = Color(0xFF1C1C1E)
    val DarkElevated = Color(0xFF242426)
    val DarkMuted = Color(0xFF2C2C2E)
    val DarkPopover = Color(0xFF2C2C2E)
    val DarkNavBar = Color(0xFF18181A)
    val DarkBorderSubtle = Color(0xFF38383A)
    val DarkBorderStrong = Color(0xFF48484A)
    val DarkTextPrimary = Color(0xFFF5F5F7)
    val DarkTextSecondary = Color(0xFFAEAEB2)
    val DarkTextMuted = Color(0xFF8E8E93)
    val DarkAccent = Color(0xFF4F46E5)
    val DarkAccentEnd = Color(0xFF6366F1)
    val DarkAccentContainer = Color(0xFF23244A)
    val DarkTextAccent = Color(0xFF8E97FF)
    val DarkSuccess = Color(0xFF30D158)
    val DarkWarning = Color(0xFFFF9F0A)
    val DarkError = Color(0xFFFF453A)
    val DarkInfo = Color(0xFF64D2FF)
}

@Immutable
data class AstryxPalette(
    val isDark: Boolean,
    val body: Color,
    val surface: Color,
    val card: Color,
    val elevated: Color,
    val muted: Color,
    val navBar: Color,
    val glassChrome: Color,
    val glassRim: Color,
    val divider: Color,
    val surfacePressed: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val accent: Color,
    val accentEnd: Color,
    val accentDeep: Color,
    val accentContainer: Color,
    val accentText: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val info: Color,
    val warning: Color,
    val error: Color,
    val accentGradient: Brush
)

private val DarkAstryxPalette = AstryxPalette(
    isDark = true,
    body = AstryxTokens.DarkBody,
    surface = AstryxTokens.DarkSurface,
    card = AstryxTokens.DarkCard,
    elevated = AstryxTokens.DarkElevated,
    muted = AstryxTokens.DarkMuted,
    navBar = AstryxTokens.DarkNavBar,
    glassChrome = AstryxTokens.DarkNavBar.copy(alpha = 0.94f),
    glassRim = Color.White.copy(alpha = 0.16f),
    divider = Color.White.copy(alpha = 0.10f),
    surfacePressed = Color.White.copy(alpha = 0.08f),
    borderSubtle = AstryxTokens.DarkBorderSubtle,
    borderStrong = AstryxTokens.DarkBorderStrong,
    accent = AstryxTokens.DarkAccent,
    accentEnd = AstryxTokens.DarkAccentEnd,
    accentDeep = AstryxTokens.DarkAccentEnd,
    accentContainer = AstryxTokens.DarkAccentContainer,
    accentText = AstryxTokens.DarkTextAccent,
    textPrimary = AstryxTokens.DarkTextPrimary,
    textSecondary = AstryxTokens.DarkTextSecondary,
    textMuted = AstryxTokens.DarkTextMuted,
    success = AstryxTokens.DarkSuccess,
    info = AstryxTokens.DarkInfo,
    warning = AstryxTokens.DarkWarning,
    error = AstryxTokens.DarkError,
    accentGradient = Brush.horizontalGradient(
        listOf(AstryxTokens.DarkAccent, AstryxTokens.DarkAccent)
    )
)

private val LightAstryxPalette = AstryxPalette(
    isDark = false,
    body = AstryxTokens.LightBody,
    surface = AstryxTokens.LightSurface,
    card = AstryxTokens.LightCard,
    elevated = AstryxTokens.LightElevated,
    muted = AstryxTokens.LightMuted,
    navBar = AstryxTokens.LightNavBar,
    glassChrome = AstryxTokens.LightNavBar.copy(alpha = 0.96f),
    glassRim = Color.Black.copy(alpha = 0.10f),
    divider = Color.Black.copy(alpha = 0.08f),
    surfacePressed = Color.Black.copy(alpha = 0.05f),
    borderSubtle = AstryxTokens.LightBorderSubtle,
    borderStrong = AstryxTokens.LightBorderStrong,
    accent = AstryxTokens.LightAccent,
    accentEnd = AstryxTokens.LightAccentEnd,
    accentDeep = AstryxTokens.LightAccentEnd,
    accentContainer = AstryxTokens.LightAccentContainer,
    accentText = AstryxTokens.LightTextAccent,
    textPrimary = AstryxTokens.LightTextPrimary,
    textSecondary = AstryxTokens.LightTextSecondary,
    textMuted = AstryxTokens.LightTextMuted,
    success = AstryxTokens.LightSuccess,
    info = AstryxTokens.LightInfo,
    warning = AstryxTokens.LightWarning,
    error = AstryxTokens.LightError,
    accentGradient = Brush.horizontalGradient(
        listOf(AstryxTokens.LightAccent, AstryxTokens.LightAccent)
    )
)

val LocalAstryxPalette = staticCompositionLocalOf { DarkAstryxPalette }

private val DarkColorScheme = darkColorScheme(
    primary = AstryxTokens.DarkAccent,
    onPrimary = Color.White,
    primaryContainer = AstryxTokens.DarkAccentContainer,
    onPrimaryContainer = AstryxTokens.DarkTextAccent,
    secondary = AstryxTokens.DarkInfo,
    onSecondary = Color.White,
    secondaryContainer = AstryxTokens.DarkMuted,
    onSecondaryContainer = AstryxTokens.DarkTextPrimary,
    tertiary = AstryxTokens.DarkSuccess,
    background = AstryxTokens.DarkBody,
    onBackground = AstryxTokens.DarkTextPrimary,
    surface = AstryxTokens.DarkSurface,
    onSurface = AstryxTokens.DarkTextPrimary,
    surfaceVariant = AstryxTokens.DarkMuted,
    onSurfaceVariant = AstryxTokens.DarkTextSecondary,
    surfaceContainerLowest = AstryxTokens.DarkBody,
    surfaceContainerLow = AstryxTokens.DarkSurface,
    surfaceContainer = AstryxTokens.DarkCard,
    surfaceContainerHigh = AstryxTokens.DarkMuted,
    surfaceContainerHighest = AstryxTokens.DarkElevated,
    outline = AstryxTokens.DarkBorderStrong,
    outlineVariant = AstryxTokens.DarkBorderSubtle,
    error = AstryxTokens.DarkError,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = AstryxTokens.LightAccent,
    onPrimary = Color.White,
    primaryContainer = AstryxTokens.LightAccentContainer,
    onPrimaryContainer = AstryxTokens.LightTextAccent,
    secondary = AstryxTokens.LightInfo,
    onSecondary = Color.White,
    secondaryContainer = AstryxTokens.LightMuted,
    onSecondaryContainer = AstryxTokens.LightTextPrimary,
    tertiary = AstryxTokens.LightSuccess,
    background = AstryxTokens.LightBody,
    onBackground = AstryxTokens.LightTextPrimary,
    surface = AstryxTokens.LightSurface,
    onSurface = AstryxTokens.LightTextPrimary,
    surfaceVariant = AstryxTokens.LightMuted,
    onSurfaceVariant = AstryxTokens.LightTextSecondary,
    surfaceContainerLowest = AstryxTokens.LightSurface,
    surfaceContainerLow = AstryxTokens.LightBody,
    surfaceContainer = AstryxTokens.LightCard,
    surfaceContainerHigh = AstryxTokens.LightMuted,
    surfaceContainerHighest = AstryxTokens.LightPopover,
    outline = AstryxTokens.LightBorderStrong,
    outlineVariant = AstryxTokens.LightBorderSubtle,
    error = AstryxTokens.LightError,
    onError = Color.White
)

// Apple HIG Typography Scale (minimum >= 11sp, zero thin weights on small sizes)
private val AstryxTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

@Composable
fun KVDownloadTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val palette = if (darkTheme) DarkAstryxPalette else LightAstryxPalette
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalAstryxPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = AstryxTypography,
            content = content
        )
    }
}
