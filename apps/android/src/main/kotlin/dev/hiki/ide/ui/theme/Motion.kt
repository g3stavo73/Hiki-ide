package dev.hiki.ide.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.staticCompositionLocalOf

/** Whether expressive, spring-based motion is enabled by the user. */
val LocalExpressiveMotion = staticCompositionLocalOf { true }

/**
 * Spatial animation spec for container transitions.
 *
 * Expressive mode uses a low-stiffness spring, matching the Material 3 Expressive motion language;
 * the standard mode falls back to a short tween.
 */
fun <T> spatialSpec(expressive: Boolean): FiniteAnimationSpec<T> =
    if (expressive) {
        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
    } else {
        tween(durationMillis = 300)
    }
