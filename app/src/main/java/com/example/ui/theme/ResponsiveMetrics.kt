package com.example.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Responsive breakpoint classes covering everything from 4-inch compact smartphones (~320dp width)
 * to modern flagship smartphones (360-440dp), foldables (600-839dp), and tablets (840dp+).
 */
enum class ScreenSizeClass {
    ULTRA_COMPACT, // < 360.dp (4-inch & small budget Android phones)
    COMPACT,       // 360.dp .. 599.dp (modern smartphones)
    MEDIUM,        // 600.dp .. 839.dp (foldables, landscape phones, small tablets)
    EXPANDED       // >= 840.dp (large tablets, ChromeOS, desktop windows)
}

@Immutable
data class ResponsiveMetrics(
    val widthDp: Dp = 400.dp,
    val heightDp: Dp = 800.dp,
    val sizeClass: ScreenSizeClass = ScreenSizeClass.COMPACT
) {
    val isUltraCompact: Boolean get() = sizeClass == ScreenSizeClass.ULTRA_COMPACT
    val isCompactPhone: Boolean get() = sizeClass == ScreenSizeClass.ULTRA_COMPACT || sizeClass == ScreenSizeClass.COMPACT
    val isWideScreen: Boolean get() = sizeClass == ScreenSizeClass.MEDIUM || sizeClass == ScreenSizeClass.EXPANDED
    val isExpanded: Boolean get() = sizeClass == ScreenSizeClass.EXPANDED

    val horizontalPadding: Dp
        get() = when (sizeClass) {
            ScreenSizeClass.ULTRA_COMPACT -> 10.dp
            ScreenSizeClass.COMPACT -> 16.dp
            ScreenSizeClass.MEDIUM -> 20.dp
            ScreenSizeClass.EXPANDED -> 28.dp
        }

    val cardPadding: Dp
        get() = when (sizeClass) {
            ScreenSizeClass.ULTRA_COMPACT -> 12.dp
            ScreenSizeClass.COMPACT -> 16.dp
            ScreenSizeClass.MEDIUM -> 18.dp
            ScreenSizeClass.EXPANDED -> 20.dp
        }

    val sectionSpacing: Dp
        get() = when (sizeClass) {
            ScreenSizeClass.ULTRA_COMPACT -> 10.dp
            ScreenSizeClass.COMPACT -> 14.dp
            ScreenSizeClass.MEDIUM -> 16.dp
            ScreenSizeClass.EXPANDED -> 20.dp
        }

    val itemSpacing: Dp
        get() = when (sizeClass) {
            ScreenSizeClass.ULTRA_COMPACT -> 8.dp
            ScreenSizeClass.COMPACT -> 12.dp
            ScreenSizeClass.MEDIUM -> 14.dp
            ScreenSizeClass.EXPANDED -> 16.dp
        }

    val maxContentWidth: Dp
        get() = when (sizeClass) {
            ScreenSizeClass.ULTRA_COMPACT -> 600.dp
            ScreenSizeClass.COMPACT -> 680.dp
            ScreenSizeClass.MEDIUM -> 840.dp
            ScreenSizeClass.EXPANDED -> 1120.dp
        }

    /** 2 columns on 4-inch / narrow screens (<380dp) so KPI tiles never squeeze or clip text */
    val metricGridColumns: Int
        get() = if (widthDp < 380.dp) 2 else 4

    /** 2 columns for feed/class cards on large tablets */
    val feedColumns: Int
        get() = if (sizeClass == ScreenSizeClass.EXPANDED) 2 else 1
}

val LocalResponsiveMetrics = staticCompositionLocalOf { ResponsiveMetrics() }

@Composable
fun ProvideResponsiveMetrics(
    modifier: Modifier = Modifier.fillMaxSize(),
    content: @Composable (ResponsiveMetrics) -> Unit
) {
    BoxWithConstraints(modifier = modifier) {
        val sizeClass = when {
            maxWidth < 360.dp -> ScreenSizeClass.ULTRA_COMPACT
            maxWidth < 600.dp -> ScreenSizeClass.COMPACT
            maxWidth < 840.dp -> ScreenSizeClass.MEDIUM
            else -> ScreenSizeClass.EXPANDED
        }
        val metrics = ResponsiveMetrics(
            widthDp = maxWidth,
            heightDp = maxHeight,
            sizeClass = sizeClass
        )
        CompositionLocalProvider(LocalResponsiveMetrics provides metrics) {
            content(metrics)
        }
    }
}
