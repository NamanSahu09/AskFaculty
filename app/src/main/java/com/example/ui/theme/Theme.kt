package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    fun next(): AppThemeMode = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> SYSTEM
    }
}

@Immutable
data class AskFacultyExtraColors(
    val isDark: Boolean,
    val cardBorder: Color,
    val cardSurfaceElevated: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val meetAccent: Color,
    val meetContainer: Color,
    val calendarAccent: Color,
    val gmailAccent: Color,
    val codeBackground: Color,
    val codeText: Color,
    val codeHeader: Color,
    val heroStart: Color,
    val heroEnd: Color
)

val LightExtraColors = AskFacultyExtraColors(
    isDark = false,
    cardBorder = OutlineVariantLight,
    cardSurfaceElevated = SurfaceElevatedLight,
    success = SuccessGreen,
    successContainer = Color(0xFFDCFCE7),
    warning = WarningAmber,
    warningContainer = Color(0xFFFEF3C7),
    meetAccent = MeetGreen,
    meetContainer = Color(0xFFE0F2F1),
    calendarAccent = CalendarBlue,
    gmailAccent = GmailRed,
    codeBackground = Color(0xFF0F172A),
    codeText = Color(0xFFE2E8F0),
    codeHeader = Color(0xFF94A3B8),
    heroStart = Color(0xFF1E3A8A),
    heroEnd = Color(0xFF0F766E)
)

val DarkExtraColors = AskFacultyExtraColors(
    isDark = true,
    cardBorder = OutlineVariantDark,
    cardSurfaceElevated = SurfaceElevatedDark,
    success = SuccessGreenDark,
    successContainer = Color(0xFF0F2E1D),
    warning = WarningAmberDark,
    warningContainer = Color(0xFF3A2506),
    meetAccent = MeetGreenDark,
    meetContainer = Color(0xFF0B2E2B),
    calendarAccent = Color(0xFF60A5FA),
    gmailAccent = Color(0xFFF87171),
    codeBackground = Color(0xFF070B14),
    codeText = Color(0xFFE2E8F0),
    codeHeader = Color(0xFF94A3B8),
    heroStart = Color(0xFF172554),
    heroEnd = Color(0xFF115E59)
)

val LocalExtraColors = staticCompositionLocalOf { LightExtraColors }

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryBlueDark,
    onPrimary = OnPrimaryBlueDark,
    primaryContainer = PrimaryBlueContainerDark,
    onPrimaryContainer = OnPrimaryBlueContainerDark,
    secondary = SecondaryTealDark,
    onSecondary = OnSecondaryTealDark,
    secondaryContainer = SecondaryTealContainerDark,
    onSecondaryContainer = OnSecondaryTealContainerDark,
    tertiary = TertiaryAmberDark,
    onTertiary = OnTertiaryAmberDark,
    tertiaryContainer = TertiaryAmberContainerDark,
    onTertiaryContainer = OnTertiaryAmberContainerDark,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorRedDark
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = PrimaryBlueContainer,
    onPrimaryContainer = OnPrimaryBlueContainer,
    secondary = SecondaryTeal,
    onSecondary = Color.White,
    secondaryContainer = SecondaryTealContainer,
    onSecondaryContainer = OnSecondaryTealContainer,
    tertiary = TertiaryAmber,
    onTertiary = Color.White,
    tertiaryContainer = TertiaryAmberContainer,
    onTertiaryContainer = OnTertiaryAmberContainer,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorRed
)

@Composable
fun AskFacultyTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalExtraColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) = AskFacultyTheme(
    themeMode = if (darkTheme) AppThemeMode.DARK else AppThemeMode.LIGHT,
    dynamicColor = dynamicColor,
    content = content
)
