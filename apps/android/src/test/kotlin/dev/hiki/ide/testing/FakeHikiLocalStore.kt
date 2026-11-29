package dev.hiki.ide.testing

import dev.hiki.ide.data.ProjectSummary
import dev.hiki.ide.data.local.HikiLocalStore
import dev.hiki.ide.data.local.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** In-memory [HikiLocalStore] for unit tests. */
class FakeHikiLocalStore(
    projects: List<ProjectSummary> = emptyList(),
    settings: UserSettings = UserSettings(),
    notes: Map<String, String> = emptyMap(),
) : HikiLocalStore {

    private val projectsState = MutableStateFlow(projects)
    private val settingsState = MutableStateFlow(settings)
    private val noteStates = notes.mapValues { MutableStateFlow(it.value) }.toMutableMap()

    override val projects: Flow<List<ProjectSummary>> = projectsState
    override val settings: Flow<UserSettings> = settingsState

    override fun note(projectId: String): Flow<String> =
        noteStates.getOrPut(projectId) { MutableStateFlow("") }

    override suspend fun replaceProjects(projects: List<ProjectSummary>) {
        projectsState.value = projects
    }

    override suspend fun upsertProject(project: ProjectSummary) {
        projectsState.update { current -> current.filterNot { it.id == project.id } + project }
    }

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        settingsState.update(transform)
    }

    override suspend fun setNote(projectId: String, text: String) {
        noteStates.getOrPut(projectId) { MutableStateFlow("") }.value = text
    }

    fun noteValue(projectId: String): String =
        (noteStates[projectId] ?: MutableStateFlow("")).value

    fun settingsValue(): UserSettings = settingsState.value
}
