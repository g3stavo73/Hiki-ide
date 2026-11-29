package dev.hiki.ide.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.hiki.ide.data.local.ThemeMode

/**
 * Hiki design system entry point.
 *
 * The theme is driven by persisted user settings: theme mode, Material You wallpaper colours and
 * the expressive motion flag exposed through [LocalExpressiveMotion].
 */
@Composable
fun HikiTheme(
    themeMode: ThemeMode = ThemeMode.System,
    dynamicColor: Boolean = true,
    expressiveMotion: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val context = LocalContext.current
    val colorScheme = remember(darkTheme, dynamicColor, context) {
        when {
            dynamicColor && darkTheme -> dynamicDarkColorScheme(context)
            dynamicColor -> dynamicLightColorScheme(context)
            darkTheme -> HikiDarkColors
            else -> HikiLightColors
        }
    }

    CompositionLocalProvider(LocalExpressiveMotion provides expressiveMotion) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = HikiShapes,
            typography = HikiTypography,
            content = content,
        )
    }
}
