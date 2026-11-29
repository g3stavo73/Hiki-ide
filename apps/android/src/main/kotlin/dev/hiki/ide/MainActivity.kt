package dev.hiki.ide

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.hiki.ide.data.local.ThemeMode
import dev.hiki.ide.ui.AppViewModel
import dev.hiki.ide.ui.HikiApp
import dev.hiki.ide.ui.theme.HikiTheme

/** Hosts the Compose tree with an edge-to-edge, splash-screen aware window. */
class MainActivity : ComponentActivity() {

    private val container: AppContainer
        get() = (application as HikiApplication).container

    private val appViewModel: AppViewModel by viewModels {
        AppViewModel.factory(container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by appViewModel.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            SideEffect {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            HikiTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                expressiveMotion = settings.expressiveMotion,
            ) {
                CompositionLocalProvider(LocalAppContainer provides container) {
                    HikiApp()
                }
            }
        }
    }
}
