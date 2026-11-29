package dev.hiki.ide.ui.editor

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.hiki.ide.data.ProjectRepository
import dev.hiki.ide.data.ProjectSummary
import dev.hiki.ide.data.workspace.CommandResult
import dev.hiki.ide.data.workspace.CommandRunner
import dev.hiki.ide.data.workspace.Workspace
import dev.hiki.ide.data.workspace.WorkspaceRepository
import dev.hiki.ide.editor.FileSearch
import dev.hiki.ide.editor.Language
import dev.hiki.ide.editor.languageForPath
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** An open editor tab. */
@Immutable
data class OpenFile(
    val path: String,
    val name: String,
    val language: Language,
    val text: String,
    val savedText: String,
) {
    val isDirty: Boolean get() = text != savedText
}

/** A visible row of the file explorer. */
@Immutable
data class TreeItem(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val depth: Int,
    val expanded: Boolean,
)

enum class TerminalKind { Command, Output, Error }

@Immutable
data class TerminalEntry(
    val id: Long,
    val kind: TerminalKind,
    val text: String,
)

/** Immutable UI state of the IDE workspace. */
@Immutable
data class EditorUiState(
    val project: ProjectSummary? = null,
    val rootPath: String = "",
    val isLoading: Boolean = true,
    val tree: List<TreeItem> = emptyList(),
    val files: List<String> = emptyList(),
    val openFiles: List<OpenFile> = emptyList(),
    val activePath: String? = null,
    val treeVisible: Boolean = true,
    val terminalOpen: Boolean = false,
    val terminal: List<TerminalEntry> = emptyList(),
    val isRunning: Boolean = false,
    val quickOpenVisible: Boolean = false,
    val quickOpenQuery: String = "",
    val quickOpenResults: List<String> = emptyList(),
    val pendingDelete: String? = null,
    val pendingRename: String? = null,
    val pendingClose: String? = null,
    val message: String? = null,
) {
    val active: OpenFile? get() = openFiles.firstOrNull { it.path == activePath }
    val hasUnsaved: Boolean get() = openFiles.any { it.isDirty }
}

/**
 * The IDE workspace: file tree, editor tabs, integrated shell and quick open.
 *
 * All file and process work runs on [ioDispatcher]; the state is published as a single immutable
 * snapshot so the UI never observes a half-applied operation.
 */
class EditorViewModel(
    private val projectId: String,
    private val repository: ProjectRepository,
    private val workspaces: WorkspaceRepository,
    private val runner: CommandRunner,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    private val expanded = mutableSetOf<String>()
    private var workspace: Workspace? = null
    private var commandJob: Job? = null
    private var nextEntryId = 0L

    init {
        load()
    }

    fun toggleTree() {
        _state.update { it.copy(treeVisible = !it.treeVisible) }
    }

    fun setTreeVisible(visible: Boolean) {
        _state.update { it.copy(treeVisible = visible) }
    }

    fun toggleDirectory(path: String) {
        if (!expanded.remove(path)) {
            expanded += path
        }
        refreshTree()
    }

    fun refresh() {
        refreshFiles()
    }

    fun openFile(path: String) {
        if (_state.value.openFiles.any { it.path == path }) {
            _state.update { it.copy(activePath = path) }
            return
        }
        viewModelScope.launch {
            val ws = workspace ?: return@launch
            val result = withContext(ioDispatcher) { runCatching { ws.read(path) } }
            val text = result.getOrNull()
            if (text == null) {
                report(result.exceptionOrNull()?.message ?: "Cannot open $path")
                return@launch
            }
            val tab = OpenFile(
                path = path,
                name = path.substringAfterLast('/'),
                language = languageForPath(path),
                text = text,
                savedText = text,
            )
            _state.update { it.copy(openFiles = it.openFiles + tab, activePath = path) }
        }
    }

    fun selectFile(path: String) {
        _state.update { it.copy(activePath = path) }
    }

    fun updateActiveText(text: String) {
        val path = _state.value.activePath ?: return
        _state.update { state ->
            state.copy(
                openFiles = state.openFiles.map { file ->
                    if (file.path == path) file.copy(text = text) else file
                },
            )
        }
    }

    fun save() {
        val path = _state.value.activePath ?: return
        saveAll(listOf(path))
    }

    fun saveAll() {
        saveAll(_state.value.openFiles.filter { it.isDirty }.map { it.path })
    }

    fun requestClose(path: String) {
        val file = _state.value.openFiles.firstOrNull { it.path == path } ?: return
        if (file.isDirty) {
            _state.update { it.copy(pendingClose = path) }
        } else {
            close(path)
        }
    }

    fun confirmClose(save: Boolean) {
        val path = _state.value.pendingClose ?: return
        val file = _state.value.openFiles.firstOrNull { it.path == path }
        val ws = workspace
        if (save && file != null && ws != null) {
            viewModelScope.launch {
                val result = withContext(ioDispatcher) { runCatching { ws.write(file.path, file.text) } }
                result.exceptionOrNull()?.let { report(it.message ?: "Save failed") }
            }
        }
        _state.update { it.copy(pendingClose = null) }
        close(path)
    }

    fun cancelClose() {
        _state.update { it.copy(pendingClose = null) }
    }

    fun createFile(parent: String, name: String) {
        createEntry(parent, name, directory = false)
    }

    fun createDirectory(parent: String, name: String) {
        createEntry(parent, name, directory = true)
    }

    fun requestDelete(path: String) {
        _state.update { it.copy(pendingDelete = path) }
    }

    fun cancelDelete() {
        _state.update { it.copy(pendingDelete = null) }
    }

    fun confirmDelete() {
        val path = _state.value.pendingDelete ?: return
        viewModelScope.launch {
            val ws = workspace ?: return@launch
            val result = withContext(ioDispatcher) { runCatching { ws.delete(path) } }
            if (result.isFailure) {
                report(result.exceptionOrNull()?.message ?: "Cannot delete $path")
                _state.update { it.copy(pendingDelete = null) }
                return@launch
            }
            expanded.removeAll { it == path || it.startsWith("$path/") }
            _state.update { state ->
                val remaining = state.openFiles.filterNot { it.path == path || it.path.startsWith("$path/") }
                val active = if (remaining.any { it.path == state.activePath }) {
                    state.activePath
                } else {
                    remaining.lastOrNull()?.path
                }
                state.copy(
                    openFiles = remaining,
                    activePath = active,
                    pendingDelete = null,
                    message = "Deleted $path",
                )
            }
            refreshFiles()
        }
    }

    fun requestRename(path: String) {
        _state.update { it.copy(pendingRename = path) }
    }

    fun cancelRename() {
        _state.update { it.copy(pendingRename = null) }
    }

    fun confirmRename(newName: String) {
        val path = _state.value.pendingRename ?: return
        val name = newName.trim()
        if (name.isEmpty() || name.contains('/') || name.contains('\\')) {
            report("Invalid name")
            return
        }
        viewModelScope.launch {
            val ws = workspace ?: return@launch
            val result = withContext(ioDispatcher) { runCatching { ws.rename(path, name) } }
            val newPath = result.getOrElse { error ->
                report(error.message ?: "Cannot rename $path")
                return@launch
            }
            val moved = expanded.filter { it == path || it.startsWith("$path/") }
            moved.forEach { old ->
                expanded.remove(old)
                expanded += newPath + old.removePrefix(path)
            }
            _state.update { state ->
                val files = state.openFiles.map { file ->
                    when {
                        file.path == path -> file.copy(path = newPath, name = newPath.substringAfterLast('/'))
                        file.path.startsWith("$path/") -> {
                            val updatedPath = newPath + file.path.removePrefix(path)
                            file.copy(path = updatedPath, name = updatedPath.substringAfterLast('/'))
                        }
                        else -> file
                    }
                }
                val active = when {
                    state.activePath == path -> newPath
                    state.activePath?.startsWith("$path/") == true ->
                        newPath + state.activePath.removePrefix(path)
                    else -> state.activePath
                }
                state.copy(openFiles = files, activePath = active, pendingRename = null, message = "Renamed to $name")
            }
            refreshFiles()
        }
    }

    fun toggleTerminal() {
        _state.update { it.copy(terminalOpen = !it.terminalOpen) }
    }

    fun runCommand(command: String) {
        if (command.isBlank()) {
            return
        }
        val ws = workspace ?: return
        appendTerminal(TerminalKind.Command, "$ $command")
        _state.update { it.copy(terminalOpen = true, isRunning = true) }
        commandJob = viewModelScope.launch {
            val result = try {
                runner.run(command, ws.root)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                CommandResult(-1, error.message ?: "Command failed")
            }
            _state.update {
                it.copy(
                    isRunning = false,
                    terminal = (it.terminal + TerminalEntry(
                        id = nextEntryId++,
                        kind = if (result.isSuccess) TerminalKind.Output else TerminalKind.Error,
                        text = result.output.trimEnd().ifEmpty { "(no output)" },
                    )).takeLast(MAX_TERMINAL_ENTRIES),
                )
            }
        }
    }

    fun runBuildScript() {
        val files = _state.value.files
        val script = files.firstOrNull { it == "scripts/build.sh" } ?: files.firstOrNull { it.endsWith(".sh") }
        if (script == null) {
            report("No shell script to run")
            return
        }
        runCommand("sh ${shellQuote(script)}")
    }

    fun stopCommand() {
        if (commandJob?.isActive != true) {
            return
        }
        commandJob?.cancel()
        commandJob = null
        _state.update { it.copy(isRunning = false) }
        appendTerminal(TerminalKind.Error, "Stopped")
    }

    fun clearTerminal() {
        _state.update { it.copy(terminal = emptyList()) }
    }

    fun openQuickOpen() {
        _state.update {
            it.copy(
                quickOpenVisible = true,
                quickOpenQuery = "",
                quickOpenResults = it.files.take(QUICK_OPEN_LIMIT),
            )
        }
    }

    fun closeQuickOpen() {
        _state.update { it.copy(quickOpenVisible = false, quickOpenQuery = "", quickOpenResults = emptyList()) }
    }

    fun onQuickOpenQueryChange(query: String) {
        _state.update {
            it.copy(quickOpenQuery = query, quickOpenResults = FileSearch.rank(query, it.files, QUICK_OPEN_LIMIT))
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    private fun load() {
        viewModelScope.launch {
            repository.refresh()
            val project = repository.projects.first().firstOrNull { it.id == projectId }
            if (project == null) {
                _state.update {
                    it.copy(isLoading = false, message = "This project is no longer available")
                }
                return@launch
            }
            val (ws, files) = withContext(ioDispatcher) {
                val opened = workspaces.ensureSeeded(project.id, project.name)
                opened to opened.listFiles()
            }
            workspace = ws
            val tree = withContext(ioDispatcher) { buildTree(ws) }
            _state.update {
                it.copy(
                    project = project,
                    rootPath = ws.root.absolutePath,
                    tree = tree,
                    files = files,
                    isLoading = false,
                )
            }
            val start = files.firstOrNull { it == DEFAULT_FILE } ?: files.firstOrNull()
            if (start != null) {
                openFile(start)
            }
        }
    }

    private fun saveAll(paths: List<String>) {
        if (paths.isEmpty()) {
            return
        }
        viewModelScope.launch {
            val ws = workspace ?: return@launch
            val snapshot = _state.value.openFiles.filter { it.path in paths }
            val result = withContext(ioDispatcher) {
                runCatching { snapshot.forEach { ws.write(it.path, it.text) } }
            }
            if (result.isFailure) {
                report(result.exceptionOrNull()?.message ?: "Save failed")
                return@launch
            }
            _state.update { state ->
                state.copy(
                    openFiles = state.openFiles.map { file ->
                        if (file.path in paths) file.copy(savedText = file.text) else file
                    },
                    message = if (paths.size == 1) "Saved ${paths.first()}" else "Saved ${paths.size} files",
                )
            }
        }
    }

    private fun createEntry(parent: String, rawName: String, directory: Boolean) {
        val name = rawName.trim()
        if (name.isEmpty() || name.contains('/') || name.contains('\\')) {
            report("Invalid name")
            return
        }
        val path = if (parent.isEmpty()) name else "$parent/$name"
        viewModelScope.launch {
            val ws = workspace ?: return@launch
            val result = withContext(ioDispatcher) {
                runCatching {
                    if (directory) ws.createDirectory(path) else ws.createFile(path)
                }
            }
            if (result.isFailure) {
                report(result.exceptionOrNull()?.message ?: "Cannot create $name")
                return@launch
            }
            if (parent.isNotEmpty()) {
                expanded += parent
            }
            refreshFiles()
            if (!directory) {
                openFile(path)
            }
            report("Created $path")
        }
    }

    private fun close(path: String) {
        _state.update { state ->
            val remaining = state.openFiles.filterNot { it.path == path }
            val active = if (state.activePath == path) remaining.lastOrNull()?.path else state.activePath
            state.copy(openFiles = remaining, activePath = active)
        }
    }

    private fun refreshTree() {
        viewModelScope.launch {
            val ws = workspace ?: return@launch
            val tree = withContext(ioDispatcher) { buildTree(ws) }
            _state.update { it.copy(tree = tree) }
        }
    }

    private fun refreshFiles() {
        viewModelScope.launch {
            val ws = workspace ?: return@launch
            val (tree, files) = withContext(ioDispatcher) { buildTree(ws) to ws.listFiles() }
            _state.update { it.copy(tree = tree, files = files) }
        }
    }

    private fun buildTree(ws: Workspace): List<TreeItem> {
        val items = mutableListOf<TreeItem>()
        fun visit(directory: String, depth: Int) {
            ws.entries(directory).forEach { entry ->
                val isExpanded = entry.isDirectory && entry.path in expanded
                items += TreeItem(entry.path, entry.name, entry.isDirectory, depth, isExpanded)
                if (isExpanded) {
                    visit(entry.path, depth + 1)
                }
            }
        }
        visit("", 0)
        return items
    }

    private fun appendTerminal(kind: TerminalKind, text: String) {
        _state.update {
            it.copy(
                terminal = (it.terminal + TerminalEntry(nextEntryId++, kind, text)).takeLast(MAX_TERMINAL_ENTRIES),
            )
        }
    }

    private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    private fun report(message: String) {
        _state.update { it.copy(message = message) }
    }

    companion object {
        private const val DEFAULT_FILE = "README.md"
        private const val QUICK_OPEN_LIMIT = 30
        private const val MAX_TERMINAL_ENTRIES = 400

        fun factory(
            projectId: String,
            repository: ProjectRepository,
            workspaces: WorkspaceRepository,
            runner: CommandRunner,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { EditorViewModel(projectId, repository, workspaces, runner) }
        }
    }
}
