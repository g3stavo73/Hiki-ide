package dev.hiki.ide.ui.projects

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.hiki.ide.data.ProjectRepository
import dev.hiki.ide.data.ProjectSummary
import dev.hiki.ide.data.workspace.WorkspaceRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Immutable UI state of the projects screen. */
@Immutable
data class ProjectsUiState(
    val projects: List<ProjectSummary> = emptyList(),
    val query: String = "",
    val kind: String? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
) {
    /** Kinds present in the project list, used for the filter chips. */
    val kinds: List<String> = projects.map(ProjectSummary::kind).distinct().sorted()

    /** Projects after applying the query and the kind filter. */
    val visibleProjects: List<ProjectSummary> = projects.filter(::matches)

    private fun matches(project: ProjectSummary): Boolean =
        (kind == null || project.kind == kind) &&
            (
                query.isBlank() ||
                    project.name.contains(query, ignoreCase = true) ||
                    project.id.contains(query, ignoreCase = true) ||
                    project.kind.contains(query, ignoreCase = true)
                )
}

/** One-off effects reported by the projects screen. */
sealed interface ProjectsEvent {
    data class Created(val name: String) : ProjectsEvent

    data class Failed(val message: String?) : ProjectsEvent
}

/** Owns project state, search, filtering and write-through to the repository. */
class ProjectsViewModel(
    private val repository: ProjectRepository,
    private val savedStateHandle: SavedStateHandle,
    private val workspaces: WorkspaceRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val query = savedStateHandle.getStateFlow(KEY_QUERY, "")
    private val kind = savedStateHandle.getStateFlow<String?>(KEY_KIND, null)
    private val status = MutableStateFlow(LoadStatus())

    private val eventsChannel = Channel<ProjectsEvent>(Channel.BUFFERED)
    val events: Flow<ProjectsEvent> = eventsChannel.receiveAsFlow()

    val uiState: StateFlow<ProjectsUiState> = combine(
        repository.projects,
        query,
        kind,
        status,
    ) { projects, query, kind, status ->
        ProjectsUiState(
            projects = projects,
            query = query,
            kind = kind,
            isLoading = status.isLoading,
            isRefreshing = status.isRefreshing,
            errorMessage = status.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = ProjectsUiState(),
    )

    init {
        load(LoadMode.Initial)
    }

    fun onQueryChange(value: String) {
        savedStateHandle[KEY_QUERY] = value
    }

    fun onKindSelected(value: String?) {
        savedStateHandle[KEY_KIND] = value
    }

    fun refresh() {
        load(LoadMode.Refresh)
    }

    fun retry() {
        load(LoadMode.Initial)
    }

    fun createProject(name: String) {
        if (name.isBlank()) {
            return
        }
        viewModelScope.launch {
            repository.createProject(name)
                .onSuccess { project ->
                    withContext(ioDispatcher) {
                        runCatching { workspaces.ensureSeeded(project.id, project.name) }
                    }
                    eventsChannel.send(ProjectsEvent.Created(project.name))
                }
                .onFailure { error -> eventsChannel.send(ProjectsEvent.Failed(error.message)) }
        }
    }

    private fun load(mode: LoadMode) {
        viewModelScope.launch {
            status.update {
                it.copy(
                    isLoading = mode == LoadMode.Initial,
                    isRefreshing = mode == LoadMode.Refresh,
                    errorMessage = null,
                )
            }
            repository.refresh()
                .onFailure { error ->
                    status.update { it.copy(errorMessage = error.message ?: "Failed to load projects") }
                }
            status.update { it.copy(isLoading = false, isRefreshing = false) }
        }
    }

    private enum class LoadMode { Initial, Refresh }

    private data class LoadStatus(
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val errorMessage: String? = null,
    )

    companion object {
        private const val KEY_QUERY = "projects.query"
        private const val KEY_KIND = "projects.kind"
        private const val STOP_TIMEOUT_MS = 5_000L

        fun factory(
            repository: ProjectRepository,
            workspaces: WorkspaceRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ProjectsViewModel(repository, createSavedStateHandle(), workspaces) }
        }
    }
}
