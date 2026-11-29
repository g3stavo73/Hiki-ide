package dev.hiki.ide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.hiki.ide.ui.HikiApp
import dev.hiki.ide.ui.ProjectsViewModel
import dev.hiki.ide.ui.theme.HikiTheme

/** Hosts the Compose tree. */
class MainActivity : ComponentActivity() {

    private val viewModel: ProjectsViewModel by viewModels {
        ProjectsViewModel.factory((application as HikiApplication).bridge)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HikiTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                HikiApp(
                    state = state,
                    onCreateProject = viewModel::createProject,
                )
            }
        }
    }
}
