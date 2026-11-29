package dev.hiki.ide.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val HikiViolet = Color(0xFF6D3BF5)
private val HikiVioletLight = Color(0xFFB9A2FF)
private val HikiBlue = Color(0xFF3E5EDE)
private val HikiBlueLight = Color(0xFF9DB4FF)
private val HikiInk = Color(0xFF16121F)
private val HikiNight = Color(0xFF0B0A12)

private val LightColors = lightColorScheme(
    primary = HikiViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE7FF),
    onPrimaryContainer = Color(0xFF1E1145),
    secondary = HikiBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8FF),
    onSecondaryContainer = Color(0xFF101A44),
    tertiary = Color(0xFF8A4BF6),
    background = Color(0xFFFBFAFF),
    onBackground = HikiInk,
    surface = Color(0xFFFBFAFF),
    onSurface = HikiInk,
)

private val DarkColors = darkColorScheme(
    primary = HikiVioletLight,
    onPrimary = Color(0xFF24105C),
    primaryContainer = Color(0xFF3A1E8F),
    onPrimaryContainer = Color(0xFFE7DEFF),
    secondary = HikiBlueLight,
    onSecondary = Color(0xFF0A1A4A),
    secondaryContainer = Color(0xFF1B2C66),
    onSecondaryContainer = Color(0xFFDCE4FF),
    background = HikiNight,
    onBackground = Color(0xFFE9E6F2),
    surface = Color(0xFF12101B),
    onSurface = Color(0xFFE9E6F2),
)

/** Hiki design system entry point. */
@Composable
fun HikiTheme(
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
        typography = Typography(),
        content = content,
    )
}
