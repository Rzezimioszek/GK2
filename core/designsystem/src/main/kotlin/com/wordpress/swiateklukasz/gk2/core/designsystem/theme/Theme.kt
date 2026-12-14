package com.wordpress.swiateklukasz.gk2.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = Orange40,
    onPrimary = Neutral98,
    primaryContainer = Orange90,
    onPrimaryContainer = Orange10,
    secondary = Slate40,
    onSecondary = Neutral98,
    secondaryContainer = Slate90,
    onSecondaryContainer = Slate10,
    tertiary = Teal40,
    onTertiary = Neutral98,
    tertiaryContainer = Teal90,
    onTertiaryContainer = Teal10,
    error = Red40,
    errorContainer = Red90,
    onErrorContainer = Red10,
    background = Neutral98,
    onBackground = Neutral10,
    surface = Neutral98,
    onSurface = Neutral10,
    surfaceVariant = NeutralVariant90,
    onSurfaceVariant = NeutralVariant30,
    surfaceContainer = Neutral95,
    surfaceContainerHigh = Neutral90,
    outline = NeutralVariant50,
    outlineVariant = NeutralVariant80,
)

private val DarkColors = darkColorScheme(
    primary = Orange80,
    onPrimary = Orange10,
    primaryContainer = Orange30,
    onPrimaryContainer = Orange90,
    secondary = Slate80,
    onSecondary = Slate10,
    secondaryContainer = Slate30,
    onSecondaryContainer = Slate90,
    tertiary = Teal80,
    onTertiary = Teal10,
    tertiaryContainer = Teal30,
    onTertiaryContainer = Teal90,
    error = Red80,
    errorContainer = Red30,
    onErrorContainer = Red90,
    background = Neutral6,
    onBackground = Neutral90,
    surface = Neutral6,
    onSurface = Neutral90,
    surfaceVariant = NeutralVariant30,
    onSurfaceVariant = NeutralVariant80,
    surfaceContainer = Neutral12,
    surfaceContainerHigh = Neutral20,
    outline = NeutralVariant50,
    outlineVariant = NeutralVariant30,
)

/**
 * Jedyny motyw aplikacji GK2.
 *
 * @param dynamicColor kolory z tapety (Material You, Android 12+). Domyślnie wyłączone,
 * żeby zachować rozpoznawalny pomarańczowy akcent.
 */
@Composable
fun GK2Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GK2Typography,
        content = content,
    )
}
