package dev.hiki.ide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.hiki.ide.ui.HikiApp
import dev.hiki.ide.ui.IdeViewModel
import dev.hiki.ide.ui.theme.HikiTheme

/** Hosts the Compose tree and the IDE state holder. */
class MainActivity : ComponentActivity() {

    private val viewModel: IdeViewModel by viewModels {
        IdeViewModel.factory((application as HikiApplication).bridge)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val actions = remember(viewModel) { viewModel.actions() }
            HikiTheme(
                themeMode = state.themeMode,
                dynamicColor = state.isDynamicColor,
            ) {
                HikiApp(state = state, actions = actions)
            }
        }
    }
}
