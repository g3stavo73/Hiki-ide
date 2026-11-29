package dev.hiki.ide.testing

import dev.hiki.ide.data.HikiBridge
import dev.hiki.ide.data.ProjectSummary
import kotlinx.coroutines.delay

/** Controllable [HikiBridge] for unit tests. */
class FakeHikiBridge(
    initialProjects: List<ProjectSummary> = emptyList(),
) : HikiBridge {

    private val projects = initialProjects.toMutableList()

    var failure: Exception? = null

    var delayMs: Long = 0

    override suspend fun listProjects(): List<ProjectSummary> {
        delay(delayMs)
        failure?.let { throw it }
        return projects.toList()
    }

    override suspend fun createProject(name: String): ProjectSummary {
        failure?.let { throw it }
        val trimmed = name.trim()
        val slug = trimmed.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        val project = ProjectSummary(id = slug, name = trimmed, kind = "application", root = "/work/$slug")
        projects += project
        return project
    }
}
