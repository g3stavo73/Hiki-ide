package dev.hiki.ide.data.workspace

import java.io.File

/**
 * Owns the on-device directories that back each project.
 *
 * Workspaces live in the app-specific external storage, so the integrated shell and the editor see
 * the same real paths without requesting storage permissions.
 */
class WorkspaceRepository(baseDirectory: File) {

    private val base: File = baseDirectory.apply { mkdirs() }

    fun pathFor(projectId: String): String = File(base, projectId).absolutePath

    fun workspace(projectId: String): Workspace = FileWorkspace(File(base, projectId))

    /** Opens the project workspace, writing starter files the first time it is opened. */
    fun ensureSeeded(projectId: String, projectName: String): Workspace {
        val workspace = workspace(projectId)
        val hasContent = workspace.entries().isNotEmpty()
        if (!hasContent) {
            seed(workspace, projectName)
        }
        return workspace
    }

    private fun seed(workspace: Workspace, projectName: String) {
        workspace.createFile("README.md", readme(projectName))
        workspace.createFile("src/Main.kt", MAIN_KT)
        workspace.createFile("scripts/build.sh", buildScript(projectName))
    }

    private fun readme(projectName: String): String = """
        # $projectName

        Created with Hiki IDE. This is a real folder on your device: every edit in the editor is
        written straight to disk.

        ## Layout

        - `src/Main.kt` — sample Kotlin source
        - `scripts/build.sh` — run it from the integrated terminal

        Open the terminal with `Ctrl+`` and try `ls -R`.
    """.trimIndent() + "\n"

    private companion object {
        const val MAIN_KT = """package demo

fun main() {
    println("Hello from Hiki IDE")
}
"""

        fun buildScript(projectName: String) = """#!/system/bin/sh
echo "Scanning $projectName"
find . -type f -name '*.kt' | while read -r file; do
    echo "  kotlin source: ${'$'}file"
done
echo "Done."
"""
    }
}
