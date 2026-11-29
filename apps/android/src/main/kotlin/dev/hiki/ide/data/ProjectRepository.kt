package dev.hiki.ide.data

import dev.hiki.ide.data.local.HikiLocalStore
import kotlinx.coroutines.flow.Flow

/**
 * Offline-first project repository.
 *
 * The cached list is the source of truth for the UI; [refresh] reconciles it with the platform and
 * [createProject] writes through to both sides.
 */
class ProjectRepository(
    private val bridge: HikiBridge,
    private val store: HikiLocalStore,
) {
    val projects: Flow<List<ProjectSummary>> = store.projects

    suspend fun refresh(): Result<Unit> = attempt {
        store.replaceProjects(bridge.listProjects())
    }

    suspend fun createProject(name: String): Result<ProjectSummary> = attempt {
        val project = bridge.createProject(name)
        store.upsertProject(project)
        project
    }
}
