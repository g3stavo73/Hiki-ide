package dev.hiki.ide.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hiki.ide.ui.ThemeMode

private val HikiViolet = Color(0xFF6D3BF5)
private val HikiVioletLight = Color(0xFFB9A2FF)
private val HikiBlue = Color(0xFF3E5EDE)
private val HikiBlueLight = Color(0xFF9DB4FF)
private val HikiCyan = Color(0xFF58D6D0)
private val HikiInk = Color(0xFF16121F)
private val HikiNight = Color(0xFF0B0A12)

val HikiBrandGradient: Brush = Brush.linearGradient(
    colors = listOf(HikiViolet, HikiBlue, HikiCyan),
)

private val LightColors = lightColorScheme(
    primary = HikiViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE7FF),
    onPrimaryContainer = Color(0xFF1E1145),
    secondary = HikiBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8FF),
    onSecondaryContainer = Color(0xFF101A44),
    tertiary = Color(0xFF00897B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB8F2EC),
    onTertiaryContainer = Color(0xFF00201D),
    background = Color(0xFFFBFAFF),
    onBackground = HikiInk,
    surface = Color(0xFFFBFAFF),
    onSurface = HikiInk,
    surfaceVariant = Color(0xFFF0EDF8),
    onSurfaceVariant = Color(0xFF4A4558),
    surfaceContainer = Color(0xFFF5F2FC),
    surfaceContainerHigh = Color(0xFFEEE9F8),
    outline = Color(0xFF7A7488),
    outlineVariant = Color(0xFFD8D2E6),
    error = Color(0xFFB3261E),
    onError = Color.White,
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
    tertiary = Color(0xFF6FE3D9),
    onTertiary = Color(0xFF003733),
    tertiaryContainer = Color(0xFF00504A),
    onTertiaryContainer = Color(0xFFB8F2EC),
    background = HikiNight,
    onBackground = Color(0xFFE9E6F2),
    surface = Color(0xFF12101B),
    onSurface = Color(0xFFE9E6F2),
    surfaceVariant = Color(0xFF211D2C),
    onSurfaceVariant = Color(0xFFC9C2DA),
    surfaceContainer = Color(0xFF17141F),
    surfaceContainerHigh = Color(0xFF221E2D),
    outline = Color(0xFF948DA6),
    outlineVariant = Color(0xFF3A3448),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val HikiTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.3.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
    ),
)

private val HikiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Hiki design system entry point. */
@Composable
fun HikiTheme(
    themeMode: ThemeMode = ThemeMode.System,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
    }
    val colorScheme = when {
        dynamicColor -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = HikiTypography,
        shapes = HikiShapes,
        content = content,
    )
}
