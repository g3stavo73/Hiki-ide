package dev.hiki.ide.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory implementation of [HikiBridge].
 *
 * It keeps the application runnable before the JNI bridge to `libhiki_ffi` is packaged. The
 * contract and state shape match the Hiki API, so swapping the implementation does not change the
 * UI.
 */
class InMemoryHikiBridge(
    initialProjects: List<ProjectSummary> = emptyList(),
) : HikiBridge {

    private val mutex = Mutex()
    private val projects = initialProjects.toMutableList()

    override suspend fun listProjects(): List<ProjectSummary> = mutex.withLock { projects.toList() }

    override suspend fun createProject(name: String): ProjectSummary {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Project name must not be blank" }

        return mutex.withLock {
            val slug = slug(trimmed)
            require(projects.none { it.id == slug }) { "Project $slug already exists" }
            val project = ProjectSummary(
                id = slug,
                name = trimmed,
                kind = "application",
                root = "/work/$slug",
            )
            projects += project
            project
        }
    }

    private fun slug(name: String): String =
        name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifEmpty { "project" }
}
