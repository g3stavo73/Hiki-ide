package dev.hiki.ide.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Brand palette, aligned with docs/brand.
val HikiViolet = Color(0xFF6D3BF5)
val HikiVioletLight = Color(0xFFCBBEFF)
val HikiBlue = Color(0xFF3E5EDE)
val HikiBlueLight = Color(0xFFB7C4FF)
val HikiInk = Color(0xFF16121F)
val HikiNight = Color(0xFF0B0A12)

internal val HikiLightColors = lightColorScheme(
    primary = HikiViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9DFFF),
    onPrimaryContainer = Color(0xFF21005D),
    inversePrimary = HikiVioletLight,
    secondary = HikiBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE1FF),
    onSecondaryContainer = Color(0xFF00105C),
    tertiary = Color(0xFF8A4BF6),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF0DBFF),
    onTertiaryContainer = Color(0xFF2C0051),
    background = Color(0xFFFBFAFF),
    onBackground = HikiInk,
    surface = Color(0xFFFBFAFF),
    onSurface = HikiInk,
    surfaceVariant = Color(0xFFE5E1EC),
    onSurfaceVariant = Color(0xFF47464F),
    surfaceDim = Color(0xFFDCD9E2),
    surfaceBright = Color(0xFFFBFAFF),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F2FA),
    surfaceContainer = Color(0xFFF1EFF7),
    surfaceContainerHigh = Color(0xFFECE9F2),
    surfaceContainerHighest = Color(0xFFE6E3EC),
    outline = Color(0xFF78767F),
    outlineVariant = Color(0xFFC8C5D0),
    inverseSurface = Color(0xFF303036),
    inverseOnSurface = Color(0xFFF3EFF7),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    scrim = Color.Black,
)

internal val HikiDarkColors = darkColorScheme(
    primary = HikiVioletLight,
    onPrimary = Color(0xFF3A1E8F),
    primaryContainer = Color(0xFF5226CE),
    onPrimaryContainer = Color(0xFFE9DFFF),
    inversePrimary = HikiViolet,
    secondary = HikiBlueLight,
    onSecondary = Color(0xFF05297F),
    secondaryContainer = Color(0xFF26429C),
    onSecondaryContainer = Color(0xFFDCE1FF),
    tertiary = Color(0xFFDCB8FF),
    onTertiary = Color(0xFF480082),
    tertiaryContainer = Color(0xFF6A2FB5),
    onTertiaryContainer = Color(0xFFF0DBFF),
    background = HikiNight,
    onBackground = Color(0xFFE6E1E9),
    surface = Color(0xFF12101B),
    onSurface = Color(0xFFE6E1E9),
    surfaceVariant = Color(0xFF47464F),
    onSurfaceVariant = Color(0xFFC8C5D0),
    surfaceDim = HikiNight,
    surfaceBright = Color(0xFF38343F),
    surfaceContainerLowest = Color(0xFF0B0A12),
    surfaceContainerLow = Color(0xFF15131E),
    surfaceContainer = Color(0xFF1A1823),
    surfaceContainerHigh = Color(0xFF25222E),
    surfaceContainerHighest = Color(0xFF302D39),
    outline = Color(0xFF928F9A),
    outlineVariant = Color(0xFF47464F),
    inverseSurface = Color(0xFFE6E1E9),
    inverseOnSurface = Color(0xFF303036),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color.Black,
)
