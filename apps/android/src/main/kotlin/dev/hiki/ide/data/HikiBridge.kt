package dev.hiki.ide.data

import kotlinx.serialization.Serializable

/**
 * A project as presented to the UI. Mirrors the Hiki API `project` payload
 * (`crates/hiki-api`, `project.list`).
 */
@Serializable
data class ProjectSummary(
    val id: String,
    val name: String,
    val kind: String,
    val root: String = "",
)

/** Boundary between the UI and the Hiki API. */
interface HikiBridge {
    /** Returns every project known to the platform. */
    suspend fun listProjects(): List<ProjectSummary>

    /** Creates a project and returns the platform representation. */
    suspend fun createProject(name: String): ProjectSummary
}
