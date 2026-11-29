package dev.hiki.ide.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import dev.hiki.ide.R
import dev.hiki.ide.data.EditorDocument
import dev.hiki.ide.data.EngineInfo
import dev.hiki.ide.data.ExtensionInfo
import dev.hiki.ide.data.FileChange
import dev.hiki.ide.data.FileLanguage
import dev.hiki.ide.data.GitInfo
import dev.hiki.ide.data.Problem
import dev.hiki.ide.data.ProjectSummary
import dev.hiki.ide.data.TerminalEntry
import dev.hiki.ide.data.WorkspaceFile

enum class BottomPanel { Terminal, Problems, Build }

enum class ThemeMode { System, Light, Dark }

enum class BuildStatus { Idle, Running, Succeeded, Failed }

enum class CompactSection { Explorer, Editor, Terminal, Inspector }

@Immutable
data class EditorTab(
    val id: String,
    val path: String,
    val title: String,
    val language: FileLanguage,
    val content: String,
    val isDirty: Boolean = false,
)

@Immutable
data class BuildState(
    val status: BuildStatus = BuildStatus.Idle,
    val message: String = "",
    val progress: Float = 0f,
)

data class CommandAction(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val categoryRes: Int,
    val shortcut: String? = null,
    val keywords: String = "",
)

/** Immutable state of the IDE shell. */
@Immutable
data class IdeUiState(
    val projects: List<ProjectSummary> = emptyList(),
    val activeProjectId: String? = null,
    val files: List<WorkspaceFile> = emptyList(),
    val expandedPaths: Set<String> = emptySet(),
    val tabs: List<EditorTab> = emptyList(),
    val activeTabId: String? = null,
    val terminal: List<TerminalEntry> = emptyList(),
    val problems: List<Problem> = emptyList(),
    val extensions: List<ExtensionInfo> = emptyList(),
    val engines: List<EngineInfo> = emptyList(),
    val git: GitInfo = GitInfo(),
    val build: BuildState = BuildState(),
    val bottomPanel: BottomPanel = BottomPanel.Terminal,
    val isBottomPanelOpen: Boolean = true,
    val isExplorerVisible: Boolean = true,
    val isInspectorVisible: Boolean = true,
    val compactSection: CompactSection = CompactSection.Editor,
    val isCommandPaletteOpen: Boolean = false,
    val commandQuery: String = "",
    val themeMode: ThemeMode = ThemeMode.System,
    val isDynamicColor: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isPreviewData: Boolean = true,
    val cursorLine: Int = 1,
    val cursorColumn: Int = 1,
    val isNewProjectDialogOpen: Boolean = false,
)

/** All callbacks the stateless shell needs. */
data class IdeActions(
    val onSelectProject: (String) -> Unit = {},
    val onOpenNewProject: () -> Unit = {},
    val onDismissNewProject: () -> Unit = {},
    val onCreateProject: (String) -> Unit = {},
    val onOpenFile: (String) -> Unit = {},
    val onCloseTab: (String) -> Unit = {},
    val onSelectTab: (String) -> Unit = {},
    val onEditorChange: (String) -> Unit = {},
    val onCursorChange: (Int, Int) -> Unit = { _, _ -> },
    val onSave: () -> Unit = {},
    val onRunBuild: () -> Unit = {},
    val onToggleBottomPanel: () -> Unit = {},
    val onSelectBottomPanel: (BottomPanel) -> Unit = {},
    val onToggleExplorer: () -> Unit = {},
    val onToggleInspector: () -> Unit = {},
    val onOpenCommandPalette: () -> Unit = {},
    val onCloseCommandPalette: () -> Unit = {},
    val onCommandQueryChange: (String) -> Unit = {},
    val onExecuteCommand: (String) -> Unit = {},
    val onToggleExtension: (String) -> Unit = {},
    val onCycleTheme: () -> Unit = {},
    val onToggleDynamicColor: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onClearTerminal: () -> Unit = {},
    val onSelectCompactSection: (CompactSection) -> Unit = {},
)

val HikiCommands: List<CommandAction> = listOf(
    CommandAction("save", R.string.command_save, R.string.command_category_file, "Ctrl+S", "save write persist"),
    CommandAction("new-project", R.string.command_new_project, R.string.command_category_file, "Ctrl+N", "new create project"),
    CommandAction("close-tab", R.string.command_close_tab, R.string.command_category_file, "Ctrl+W", "close editor tab"),
    CommandAction("next-tab", R.string.command_next_tab, R.string.command_category_view, "Ctrl+Tab", "next editor tab"),
    CommandAction("previous-tab", R.string.command_previous_tab, R.string.command_category_view, "Ctrl+Shift+Tab", "previous editor tab"),
    CommandAction("toggle-explorer", R.string.command_toggle_explorer, R.string.command_category_view, "Ctrl+B", "files tree explorer"),
    CommandAction("toggle-inspector", R.string.command_toggle_inspector, R.string.command_category_view, null, "inspector engines extensions"),
    CommandAction("toggle-terminal", R.string.command_toggle_terminal, R.string.command_category_view, "Ctrl+J", "terminal panel"),
    CommandAction("run-build", R.string.command_run_build, R.string.command_category_build, "Ctrl+Shift+B", "build run gradle apk"),
    CommandAction("clear-terminal", R.string.command_clear_terminal, R.string.command_category_build, null, "clear terminal output"),
    CommandAction("cycle-theme", R.string.command_cycle_theme, R.string.command_category_settings, null, "theme dark light appearance"),
    CommandAction("dynamic-color", R.string.command_dynamic_color, R.string.command_category_settings, null, "material you dynamic color"),
    CommandAction("refresh", R.string.command_refresh, R.string.command_category_settings, null, "reload workspace sync"),
)

fun IdeUiState.activeTab(): EditorTab? = tabs.firstOrNull { it.id == activeTabId }

fun IdeUiState.activeProject(): ProjectSummary? = projects.firstOrNull { it.id == activeProjectId }

fun visibleWorkspaceFiles(
    files: List<WorkspaceFile>,
    expandedPaths: Set<String>,
): List<WorkspaceFile> {
    val visibleDirectories = mutableSetOf<String>()
    return files.filter { file ->
        val parent = file.parentPath
        val visible = parent == null || parent in visibleDirectories
        if (visible && file.isDirectory && file.path in expandedPaths) {
            visibleDirectories += file.path
        }
        visible
    }
}

fun List<CommandAction>.filtered(query: String): List<CommandAction> {
    val normalized = query.trim().lowercase()
    if (normalized.isEmpty()) return this
    return filter { command ->
        command.id.contains(normalized) || command.keywords.contains(normalized)
    }
}

fun cursorPosition(text: String, offset: Int): Pair<Int, Int> {
    val safeOffset = offset.coerceIn(0, text.length)
    var line = 1
    var column = 1
    for (index in 0 until safeOffset) {
        if (text[index] == '\n') {
            line += 1
            column = 1
        } else {
            column += 1
        }
    }
    return line to column
}

fun EditorDocument.toTab(): EditorTab = EditorTab(
    id = path,
    path = path,
    title = title,
    language = language,
    content = content,
)

fun WorkspaceFile.changeLabel(): String? = when (change) {
    FileChange.None -> null
    FileChange.Modified -> "M"
    FileChange.Added -> "A"
}
