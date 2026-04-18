package com.wordpress.swiateklukasz.gk2.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = GeodeticOrange,
    background = CharcoalBase,
    surface = CharcoalSurface,
    surfaceVariant = CharcoalSurfaceLow,
    onPrimary = CharcoalBase,
    onBackground = InverseSurface,
    onSurface = InverseSurface,
    secondaryContainer = CharcoalSurfaceHigh,
    onSurfaceVariant = CharcoalSurfaceHigh // Używane jako kolor etykiet pomocniczych
)

private val LightColorScheme = lightColorScheme(
    primary = GeodeticOrange,
    background = LightBase,
    surface = LightSurface,
    surfaceVariant = LightSurfaceLow,
    onPrimary = CharcoalBase,
    onBackground = TextHighContrast,
    onSurface = TextHighContrast,
    secondaryContainer = LightSurfaceHigh,
    onSurfaceVariant = LightSurfaceHigh
)

@Composable
fun GK2Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
