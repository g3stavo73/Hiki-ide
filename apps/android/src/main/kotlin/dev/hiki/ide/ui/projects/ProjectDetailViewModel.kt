package dev.hiki.ide.ui.projects

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.hiki.ide.data.ProjectRepository
import dev.hiki.ide.data.ProjectSummary
import dev.hiki.ide.data.local.HikiLocalStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Immutable UI state of the project detail screen. */
@Immutable
data class ProjectDetailUiState(
    val project: ProjectSummary? = null,
    val note: String = "",
    val isSaved: Boolean = true,
)

/** Owns the project lookup and the debounced scratchpad autosave. */
class ProjectDetailViewModel(
    private val projectId: String,
    repository: ProjectRepository,
    private val store: HikiLocalStore,
) : ViewModel() {

    private val note = MutableStateFlow("")
    private val saved = MutableStateFlow(true)
    private var editedLocally = false
    private var saveJob: Job? = null

    val uiState: StateFlow<ProjectDetailUiState> = combine(
        repository.projects.map { projects -> projects.firstOrNull { it.id == projectId } },
        note,
        saved,
    ) { project, note, saved ->
        ProjectDetailUiState(project = project, note = note, isSaved = saved)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = ProjectDetailUiState(),
    )

    init {
        viewModelScope.launch {
            val stored = store.note(projectId).first()
            if (!editedLocally) {
                note.value = stored
            }
        }
    }

    fun onNoteChange(text: String) {
        editedLocally = true
        note.value = text
        saved.value = false
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(SAVE_DEBOUNCE_MS)
            store.setNote(projectId, text)
            saved.value = true
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L
        private const val SAVE_DEBOUNCE_MS = 400L

        fun factory(
            projectId: String,
            repository: ProjectRepository,
            store: HikiLocalStore,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ProjectDetailViewModel(projectId, repository, store) }
        }
    }
}
