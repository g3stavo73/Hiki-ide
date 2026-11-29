package dev.hiki.ide.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.hiki.ide.AppContainer
import dev.hiki.ide.data.local.HikiLocalStore
import dev.hiki.ide.data.local.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Applies presentation settings to the whole window before any screen composes. */
class AppViewModel(store: HikiLocalStore) : ViewModel() {

    val settings: StateFlow<UserSettings> = store.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings(),
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { AppViewModel(container.localStore) }
        }
    }
}
