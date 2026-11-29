package dev.hiki.ide.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.hiki.ide.data.HikiBridge
import dev.hiki.ide.data.ProjectSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Immutable UI state of the projects screen. */
data class ProjectsUiState(
    val projects: List<ProjectSummary> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

/** Owns project state for the projects screen. */
class ProjectsViewModel(
    private val bridge: HikiBridge,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectsUiState(isLoading = true))
    val uiState: StateFlow<ProjectsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching { bridge.listProjects() }
                .onSuccess { projects ->
                    _uiState.update {
                        it.copy(projects = projects, isLoading = false, errorMessage = null)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Failed to load projects")
                    }
                }
        }
    }

    fun createProject(name: String) {
        if (name.isBlank()) {
            return
        }
        viewModelScope.launch {
            runCatching { bridge.createProject(name) }
                .onSuccess { project ->
                    _uiState.update {
                        it.copy(projects = it.projects + project, errorMessage = null)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(errorMessage = error.message ?: "Failed to create project")
                    }
                }
        }
    }

    companion object {
        fun factory(bridge: HikiBridge): ViewModelProvider.Factory = viewModelFactory {
            initializer { ProjectsViewModel(bridge) }
        }
    }
}
