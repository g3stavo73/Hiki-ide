package dev.hiki.ide.data.workspace

import java.io.File

/** A direct children entry of a workspace directory. */
data class WorkspaceEntry(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long = 0L,
)

/** One line of a workspace text search. */
data class SearchMatch(
    val path: String,
    val lineNumber: Int,
    val line: String,
)

/**
 * A directory tree the editor can read and write.
 *
 * Paths are always relative to [root] and use `/` separators. Implementations must reject paths
 * that escape the root.
 */
interface Workspace {
    val root: File

    fun entries(directory: String = ""): List<WorkspaceEntry>

    fun read(path: String): String

    fun write(path: String, text: String)

    fun createFile(path: String, initialContent: String = "")

    fun createDirectory(path: String)

    /** Renames [path], returning the new relative path. */
    fun rename(path: String, newName: String): String

    fun delete(path: String)

    fun exists(path: String): Boolean

    fun isDirectory(path: String): Boolean

    /** Every text file in the workspace, as relative paths. */
    fun listFiles(): List<String>

    fun search(query: String, limit: Int = 50): List<SearchMatch>
}
