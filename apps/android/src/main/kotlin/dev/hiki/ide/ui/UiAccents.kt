package dev.hiki.ide.ui

import androidx.compose.ui.graphics.Color
import dev.hiki.ide.data.FileLanguage

/** Stable accent per language, independent of the active color scheme. */
internal fun languageAccent(language: FileLanguage): Color = when (language) {
    FileLanguage.Kotlin -> Color(0xFF7F52FF)
    FileLanguage.Rust -> Color(0xFFDEA584)
    FileLanguage.Gradle -> Color(0xFF4CAF50)
    FileLanguage.Json -> Color(0xFFE8B04B)
    FileLanguage.Markdown -> Color(0xFF6BA6FF)
    FileLanguage.Shell -> Color(0xFF89D185)
    FileLanguage.Text -> Color(0xFF8A8496)
}
