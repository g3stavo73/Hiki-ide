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

private val HikiBlue = Color(0xFF00658F)
private val HikiBlueLight = Color(0xFF7FD0FF)
private val HikiDark = Color(0xFF00344A)

private val LightColors = lightColorScheme(
    primary = HikiBlue,
    onPrimary = Color.White,
    primaryContainer = HikiBlueLight,
    onPrimaryContainer = HikiDark,
    secondary = Color(0xFF4F616E),
)

private val DarkColors = darkColorScheme(
    primary = HikiBlueLight,
    onPrimary = HikiDark,
    primaryContainer = Color(0xFF004C6C),
    onPrimaryContainer = HikiBlueLight,
    secondary = Color(0xFFB6C9D8),
)

/** Hiki design system entry point. */
@Composable
fun HikiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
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
