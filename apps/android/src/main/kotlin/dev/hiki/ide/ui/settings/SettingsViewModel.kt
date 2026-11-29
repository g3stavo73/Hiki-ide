package dev.hiki.ide.ui.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.hiki.ide.data.local.HikiLocalStore
import dev.hiki.ide.data.local.ThemeMode
import dev.hiki.ide.data.local.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Immutable UI state of the settings screen. */
@Immutable
data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val versionName: String = "",
)

/** Persists presentation preferences and exposes them to the screen. */
class SettingsViewModel(
    private val store: HikiLocalStore,
    versionName: String,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = store.settings
        .map { SettingsUiState(settings = it, versionName = versionName) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SettingsUiState(versionName = versionName),
        )

    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }

    fun setDynamicColor(enabled: Boolean) = update { it.copy(dynamicColor = enabled) }

    fun setExpressiveMotion(enabled: Boolean) = update { it.copy(expressiveMotion = enabled) }

    private fun update(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch { store.updateSettings(transform) }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        fun factory(store: HikiLocalStore, versionName: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { SettingsViewModel(store, versionName) }
        }
    }
}
