package dev.hiki.ide.data.local

import dev.hiki.ide.data.ProjectSummary
import kotlinx.coroutines.flow.Flow

/** On-device cache and preferences used to keep the UI instant and offline-capable. */
interface HikiLocalStore {
    val projects: Flow<List<ProjectSummary>>
    val settings: Flow<UserSettings>

    fun note(projectId: String): Flow<String>

    suspend fun replaceProjects(projects: List<ProjectSummary>)

    suspend fun upsertProject(project: ProjectSummary)

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings)

    suspend fun setNote(projectId: String, text: String)
}
