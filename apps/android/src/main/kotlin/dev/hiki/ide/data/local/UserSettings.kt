package dev.hiki.ide.data.local

/** How the application resolves light and dark colours. */
enum class ThemeMode {
    System,
    Light,
    Dark,
}

/** User-controlled presentation settings, persisted across process death. */
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val dynamicColor: Boolean = true,
    val expressiveMotion: Boolean = true,
)
