package dev.hiki.ide.data

/** A project as presented to the UI. Mirrors the Hiki API `project` payload. */
data class ProjectSummary(
    val id: String,
    val name: String,
    val kind: String,
)

/** Boundary between the UI and the Hiki API. */
interface HikiBridge {
    suspend fun listProjects(): List<ProjectSummary>

    suspend fun createProject(name: String): ProjectSummary
}
