package dev.hiki.ide.data

/** A project as presented to the UI. Mirrors the Hiki API `project` payload. */
data class ProjectSummary(
    val id: String,
    val name: String,
    val kind: String,
)

/** Languages the editor can highlight without a native tokenizer. */
enum class FileLanguage(val label: String) {
    Kotlin("Kotlin"),
    Rust("Rust"),
    Gradle("Gradle"),
    Json("JSON"),
    Markdown("Markdown"),
    Shell("Shell"),
    Text("Plain text"),
    ;

    companion object {
        fun fromPath(path: String): FileLanguage {
            val name = path.substringAfterLast('/')
            return when {
                name.endsWith(".kt") -> Kotlin
                name.endsWith(".kts") -> Gradle
                name.endsWith(".rs") -> Rust
                name.endsWith(".json") -> Json
                name.endsWith(".md") -> Markdown
                name.endsWith(".sh") -> Shell
                else -> Text
            }
        }
    }
}

enum class FileChange { None, Modified, Added }

/** One row in the project tree. `parentPath` is null for top-level entries. */
data class WorkspaceFile(
    val path: String,
    val name: String,
    val parentPath: String?,
    val isDirectory: Boolean,
    val language: FileLanguage = FileLanguage.Text,
    val change: FileChange = FileChange.None,
)

/** A document opened from the workspace. */
data class EditorDocument(
    val path: String,
    val title: String,
    val language: FileLanguage,
    val content: String,
)

enum class TerminalTone { Prompt, Output, Success, Warning, Error, Muted }

data class TerminalEntry(
    val text: String,
    val tone: TerminalTone = TerminalTone.Output,
)

enum class ProblemSeverity { Error, Warning, Info }

data class Problem(
    val severity: ProblemSeverity,
    val message: String,
    val path: String,
    val line: Int,
)

data class ExtensionInfo(
    val id: String,
    val name: String,
    val version: String,
    val enabled: Boolean,
    val description: String,
)

data class GitInfo(
    val branch: String = "main",
    val ahead: Int = 0,
    val behind: Int = 0,
    val modified: Int = 0,
)

data class EngineInfo(
    val name: String,
    val version: String,
    val healthy: Boolean,
    val detail: String,
)

/** Everything the workspace screen needs for one project. */
data class WorkspaceSnapshot(
    val files: List<WorkspaceFile> = emptyList(),
    val documents: List<EditorDocument> = emptyList(),
    val terminal: List<TerminalEntry> = emptyList(),
    val problems: List<Problem> = emptyList(),
    val extensions: List<ExtensionInfo> = emptyList(),
    val engines: List<EngineInfo> = emptyList(),
    val git: GitInfo = GitInfo(),
)

/** Boundary between the UI and the Hiki API. */
interface HikiBridge {
    suspend fun listProjects(): List<ProjectSummary>

    suspend fun createProject(name: String): ProjectSummary

    suspend fun openWorkspace(projectId: String): WorkspaceSnapshot = WorkspaceSnapshot()

    suspend fun readDocument(projectId: String, path: String): EditorDocument =
        EditorDocument(
            path = path,
            title = path.substringAfterLast('/'),
            language = FileLanguage.fromPath(path),
            content = "// $path\n",
        )
}
