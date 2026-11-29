package dev.hiki.ide.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import dev.hiki.ide.R
import kotlinx.serialization.Serializable

/** Type-safe navigation routes. */
@Serializable
data object ProjectsDestination

@Serializable
data class ProjectDetailDestination(val projectId: String)

@Serializable
data object SettingsDestination

/** Top-level destinations shown in the adaptive navigation suite. */
enum class HikiDestination(
    val route: Any,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    Projects(ProjectsDestination, R.string.nav_projects, R.drawable.ic_folder),
    Settings(SettingsDestination, R.string.nav_settings, R.drawable.ic_tune),
}
