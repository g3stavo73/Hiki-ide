package dev.hiki.ide.ui.settings

import dev.hiki.ide.data.local.ThemeMode
import dev.hiki.ide.data.local.UserSettings
import dev.hiki.ide.testing.FakeHikiLocalStore
import dev.hiki.ide.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    @Test
    fun reflectsStoredSettings() = runTest(dispatcher) {
        val store = FakeHikiLocalStore(
            settings = UserSettings(
                themeMode = ThemeMode.Dark,
                dynamicColor = false,
                expressiveMotion = false,
            ),
        )
        val viewModel = SettingsViewModel(store, versionName = "0.2.0")
        backgroundScope.launch { viewModel.uiState.collect { } }
        runCurrent()

        assertEquals(ThemeMode.Dark, viewModel.uiState.value.settings.themeMode)
        assertFalse(viewModel.uiState.value.settings.dynamicColor)
        assertEquals("0.2.0", viewModel.uiState.value.versionName)
    }

    @Test
    fun persistsThemeMode() = runTest(dispatcher) {
        val store = FakeHikiLocalStore()
        val viewModel = SettingsViewModel(store, versionName = "0.2.0")

        viewModel.setThemeMode(ThemeMode.Light)
        advanceUntilIdle()

        assertEquals(ThemeMode.Light, store.settingsValue().themeMode)
    }

    @Test
    fun persistsPresentationToggles() = runTest(dispatcher) {
        val store = FakeHikiLocalStore()
        val viewModel = SettingsViewModel(store, versionName = "0.2.0")

        viewModel.setDynamicColor(false)
        viewModel.setExpressiveMotion(false)
        advanceUntilIdle()

        assertFalse(store.settingsValue().dynamicColor)
        assertFalse(store.settingsValue().expressiveMotion)
    }
}
