package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ChromeDarkBlueColorScheme = darkColorScheme(
    primary = ChromeBluePrimary,
    onPrimary = ChromeBlueOnPrimary,
    primaryContainer = ChromeBluePrimaryContainer,
    onPrimaryContainer = ChromeBlueOnPrimaryContainer,
    secondary = ChromeBlueSecondary,
    onSecondary = ChromeBlueOnSecondary,
    secondaryContainer = ChromeBlueSecondaryContainer,
    onSecondaryContainer = ChromeBlueOnSecondaryContainer,
    tertiary = ChromeIceTertiary,
    onTertiary = ChromeIceOnTertiary,
    tertiaryContainer = ChromeIceTertiaryContainer,
    onTertiaryContainer = ChromeIceOnTertiaryContainer,
    background = ChromeDarkBackground,
    onBackground = ChromeTextPrimary,
    surface = ChromeDarkSurface,
    onSurface = ChromeTextPrimary,
    surfaceVariant = ChromeDarkSurfaceContainerHigh,
    onSurfaceVariant = ChromeTextSecondary,
    surfaceDim = ChromeDarkSurfaceDim,
    surfaceContainerLowest = ChromeDarkSurfaceContainerLowest,
    surfaceContainerLow = ChromeDarkSurfaceContainerLow,
    surfaceContainer = ChromeDarkSurfaceContainer,
    surfaceContainerHigh = ChromeDarkSurfaceContainerHigh,
    surfaceContainerHighest = ChromeDarkSurfaceContainerHighest,
    outline = ChromeOutline,
    outlineVariant = ChromeOutlineVariant,
    error = ChromeError,
    onError = ChromeOnError,
    errorContainer = ChromeErrorContainer,
    onErrorContainer = ChromeOnErrorContainer
)

val PainLabShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PainLabTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = ChromeDarkBlueColorScheme,
        typography = PainLabTypography,
        shapes = PainLabShapes,
        content = content
    )
}
