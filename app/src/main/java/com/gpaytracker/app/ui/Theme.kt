package com.gpaytracker.app.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.gpaytracker.app.data.ThemeMode

// Editorial-minimal palette: warm paper & deep charcoal ink with calm forest-sage accent.
object AppPalette {
    val PositiveLight = Color(0xFF157A5E)
    val PositiveDark = Color(0xFF4CC9A3)
    val WarningLight = Color(0xFFB45309)
    val WarningDark = Color(0xFFF5B041)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF145347),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE1EFEA),
    onPrimaryContainer = Color(0xFF0E3B32),
    secondary = Color(0xFF145347),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE3EFEA),
    onSecondaryContainer = Color(0xFF0E3B32),
    background = Color(0xFFF6F5F1),
    onBackground = Color(0xFF16181D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF16181D),
    surfaceVariant = Color(0xFFECEAE4),
    onSurfaceVariant = Color(0xFF646872),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F5F1),
    surfaceContainerHigh = Color(0xFFF0EEE9),
    outline = Color(0xFFD9D6CE),
    outlineVariant = Color(0xFFE8E5DD),
    error = Color(0xFFC23B3B),
    onError = Color(0xFFFFFFFF)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF56C2A8),
    onPrimary = Color(0xFF07231D),
    primaryContainer = Color(0xFF153830),
    onPrimaryContainer = Color(0xFFC8EFE4),
    secondary = Color(0xFF56C2A8),
    onSecondary = Color(0xFF07231D),
    secondaryContainer = Color(0xFF18362F),
    onSecondaryContainer = Color(0xFFC8EFE4),
    background = Color(0xFF0D0E11),
    onBackground = Color(0xFFF2F1ED),
    surface = Color(0xFF15171C),
    onSurface = Color(0xFFF2F1ED),
    surfaceVariant = Color(0xFF20232A),
    onSurfaceVariant = Color(0xFF8C919C),
    surfaceContainer = Color(0xFF15171C),
    surfaceContainerLow = Color(0xFF0D0E11),
    surfaceContainerHigh = Color(0xFF1D2027),
    outline = Color(0xFF2A2E37),
    outlineVariant = Color(0xFF22252D),
    error = Color(0xFFE86A6A),
    onError = Color(0xFF2B0A0A)
)

private val TrackerTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontFeatureSettings = "tnum"
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
    )
)

@Composable
fun TrackerTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = TrackerTypography,
        content = content
    )
}
