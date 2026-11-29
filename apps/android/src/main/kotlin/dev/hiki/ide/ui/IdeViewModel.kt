package dev.hiki.ide.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.hiki.ide.data.HikiBridge
import dev.hiki.ide.data.ProjectSummary
import dev.hiki.ide.data.TerminalEntry
import dev.hiki.ide.data.TerminalTone
import dev.hiki.ide.data.WorkspaceFile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Owns the IDE shell state and coordinates the Hiki API boundary. */
class IdeViewModel(
    private val bridge: HikiBridge,
) : ViewModel() {

    private val _uiState = MutableStateFlow(IdeUiState(isLoading = true))
    val uiState: StateFlow<IdeUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching { bridge.listProjects() }
                .onSuccess { projects ->
                    val activeId = _uiState.value.activeProjectId
                        ?.takeIf { id -> projects.any { it.id == id } }
                        ?: projects.firstOrNull()?.id
                    _uiState.update {
                        it.copy(
                            projects = projects,
                            activeProjectId = activeId,
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                    if (activeId != null) {
                        loadWorkspace(activeId)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Failed to load projects",
                        )
                    }
                }
        }
    }

    private fun loadWorkspace(projectId: String) {
        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                tabs = emptyList(),
                activeTabId = null,
                cursorLine = 1,
                cursorColumn = 1,
            )
        }
        viewModelScope.launch {
            runCatching { bridge.openWorkspace(projectId) }
                .onSuccess { snapshot ->
                    _uiState.update { state ->
                        val documents = snapshot.documents
                        state.copy(
                            isLoading = false,
                            files = snapshot.files,
                            expandedPaths = snapshot.files
                                .filter { it.isDirectory && it.parentPath == null }
                                .take(2)
                                .map { it.path }
                                .toSet(),
                            tabs = documents.map { it.toTab() },
                            activeTabId = documents.firstOrNull()?.path,
                            terminal = snapshot.terminal,
                            problems = snapshot.problems,
                            extensions = snapshot.extensions,
                            engines = snapshot.engines,
                            git = snapshot.git,
                            build = BuildState(),
                            cursorLine = 1,
                            cursorColumn = 1,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Failed to open workspace",
                        )
                    }
                }
        }
    }

    fun selectProject(projectId: String) {
        if (_uiState.value.activeProjectId == projectId) return
        _uiState.update { it.copy(activeProjectId = projectId) }
        loadWorkspace(projectId)
    }

    fun createProject(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            runCatching { bridge.createProject(trimmed) }
                .onSuccess { project ->
                    _uiState.update { state ->
                        state.copy(
                            projects = (state.projects + project).distinctBy { it.id },
                            activeProjectId = project.id,
                            isNewProjectDialogOpen = false,
                            errorMessage = null,
                        )
                    }
                    loadWorkspace(project.id)
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.message ?: "Failed to create project") }
                }
        }
    }

    fun openFile(path: String) {
        val state = _uiState.value
        val file = state.files.firstOrNull { it.path == path } ?: return
        if (file.isDirectory) {
            toggleFolder(file)
            return
        }
        val existing = state.tabs.firstOrNull { it.path == path }
        if (existing != null) {
            _uiState.update { it.copy(activeTabId = existing.id, compactSection = CompactSection.Editor) }
            return
        }
        val projectId = state.activeProjectId ?: return
        viewModelScope.launch {
            runCatching { bridge.readDocument(projectId, path) }
                .onSuccess { document ->
                    _uiState.update { current ->
                        current.copy(
                            tabs = current.tabs + document.toTab(),
                            activeTabId = document.path,
                            compactSection = CompactSection.Editor,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.message ?: "Failed to open file") }
                }
        }
    }

    private fun toggleFolder(file: WorkspaceFile) {
        _uiState.update { state ->
            val expanded = if (file.path in state.expandedPaths) {
                state.expandedPaths - file.path
            } else {
                state.expandedPaths + file.path
            }
            state.copy(expandedPaths = expanded)
        }
    }

    fun closeTab(tabId: String) {
        _uiState.update { state ->
            val index = state.tabs.indexOfFirst { it.id == tabId }
            if (index < 0) return@update state
            val tabs = state.tabs.filterNot { it.id == tabId }
            val activeTabId = when {
                state.activeTabId != tabId -> state.activeTabId
                tabs.isEmpty() -> null
                else -> tabs[index.coerceAtMost(tabs.lastIndex)].id
            }
            state.copy(tabs = tabs, activeTabId = activeTabId)
        }
    }

    fun selectTab(tabId: String) {
        _uiState.update { it.copy(activeTabId = tabId, compactSection = CompactSection.Editor) }
    }

    fun updateActiveContent(content: String) {
        _uiState.update { state ->
            val activeId = state.activeTabId ?: return@update state
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == activeId) tab.copy(content = content, isDirty = true) else tab
                },
            )
        }
    }

    fun updateCursor(line: Int, column: Int) {
        _uiState.update { it.copy(cursorLine = line, cursorColumn = column) }
    }

    fun saveActiveTab() {
        val state = _uiState.value
        val active = state.activeTab() ?: return
        _uiState.update { current ->
            current.copy(
                tabs = current.tabs.map { if (it.id == active.id) it.copy(isDirty = false) else it },
                terminal = current.terminal + TerminalEntry("saved ${active.path}", TerminalTone.Success),
            )
        }
    }

    fun runBuild() {
        if (_uiState.value.build.status == BuildStatus.Running) return
        _uiState.update {
            it.copy(
                build = BuildState(BuildStatus.Running, "Starting preview pipeline", 0.04f),
                isBottomPanelOpen = true,
                bottomPanel = BottomPanel.Build,
                terminal = it.terminal +
                    TerminalEntry("> hiki build", TerminalTone.Prompt) +
                    TerminalEntry(
                        "Preview pipeline: Gradle and JNI execution are not connected yet.",
                        TerminalTone.Warning,
                    ),
            )
        }
        viewModelScope.launch {
            val steps = listOf(
                0.18f to "Resolving workspace",
                0.42f to "Compiling Kotlin sources",
                0.70f to "Packaging resources",
                0.92f to "Verifying native ABI",
                1.0f to "Preview build complete",
            )
            for ((progress, message) in steps) {
                delay(420)
                _uiState.update {
                    it.copy(
                        build = it.build.copy(progress = progress, message = message),
                        terminal = it.terminal + TerminalEntry(
                            message,
                            if (progress >= 1f) TerminalTone.Success else TerminalTone.Output,
                        ),
                    )
                }
            }
            _uiState.update { it.copy(build = it.build.copy(status = BuildStatus.Succeeded)) }
        }
    }

    fun toggleBottomPanel() {
        _uiState.update { it.copy(isBottomPanelOpen = !it.isBottomPanelOpen) }
    }

    fun selectBottomPanel(panel: BottomPanel) {
        _uiState.update { it.copy(bottomPanel = panel, isBottomPanelOpen = true) }
    }

    fun toggleExplorer() {
        _uiState.update { it.copy(isExplorerVisible = !it.isExplorerVisible) }
    }

    fun toggleInspector() {
        _uiState.update { it.copy(isInspectorVisible = !it.isInspectorVisible) }
    }

    fun openCommandPalette() {
        _uiState.update { it.copy(isCommandPaletteOpen = true, commandQuery = "") }
    }

    fun closeCommandPalette() {
        _uiState.update { it.copy(isCommandPaletteOpen = false, commandQuery = "") }
    }

    fun updateCommandQuery(query: String) {
        _uiState.update { it.copy(commandQuery = query) }
    }

    fun executeCommand(commandId: String) {
        when (commandId) {
            "save" -> saveActiveTab()
            "new-project" -> _uiState.update { it.copy(isNewProjectDialogOpen = true) }
            "close-tab" -> _uiState.value.activeTabId?.let(::closeTab)
            "next-tab" -> selectRelativeTab(1)
            "previous-tab" -> selectRelativeTab(-1)
            "toggle-explorer" -> toggleExplorer()
            "toggle-inspector" -> toggleInspector()
            "toggle-terminal" -> {
                val state = _uiState.value
                if (state.isBottomPanelOpen && state.bottomPanel == BottomPanel.Terminal) {
                    toggleBottomPanel()
                } else {
                    selectBottomPanel(BottomPanel.Terminal)
                }
            }
            "run-build" -> runBuild()
            "clear-terminal" -> clearTerminal()
            "cycle-theme" -> cycleTheme()
            "dynamic-color" -> toggleDynamicColor()
            "refresh" -> refresh()
        }
        _uiState.update { it.copy(isCommandPaletteOpen = false, commandQuery = "") }
    }

    private fun selectRelativeTab(delta: Int) {
        val state = _uiState.value
        if (state.tabs.isEmpty()) return
        val current = state.tabs.indexOfFirst { it.id == state.activeTabId }
        val base = if (current < 0) 0 else current + delta
        val next = ((base % state.tabs.size) + state.tabs.size) % state.tabs.size
        _uiState.update { it.copy(activeTabId = state.tabs[next].id) }
    }

    fun toggleExtension(extensionId: String) {
        _uiState.update { state ->
            state.copy(
                extensions = state.extensions.map { extension ->
                    if (extension.id == extensionId) {
                        extension.copy(enabled = !extension.enabled)
                    } else {
                        extension
                    }
                },
            )
        }
    }

    fun cycleTheme() {
        _uiState.update {
            it.copy(
                themeMode = when (it.themeMode) {
                    ThemeMode.System -> ThemeMode.Dark
                    ThemeMode.Dark -> ThemeMode.Light
                    ThemeMode.Light -> ThemeMode.System
                },
            )
        }
    }

    fun toggleDynamicColor() {
        _uiState.update { it.copy(isDynamicColor = !it.isDynamicColor) }
    }

    fun clearTerminal() {
        _uiState.update { it.copy(terminal = emptyList()) }
    }

    fun openNewProjectDialog() {
        _uiState.update { it.copy(isNewProjectDialogOpen = true) }
    }

    fun dismissNewProjectDialog() {
        _uiState.update { it.copy(isNewProjectDialogOpen = false) }
    }

    fun selectCompactSection(section: CompactSection) {
        _uiState.update { it.copy(compactSection = section) }
    }

    fun actions(): IdeActions = IdeActions(
        onSelectProject = ::selectProject,
        onOpenNewProject = ::openNewProjectDialog,
        onDismissNewProject = ::dismissNewProjectDialog,
        onCreateProject = ::createProject,
        onOpenFile = ::openFile,
        onCloseTab = ::closeTab,
        onSelectTab = ::selectTab,
        onEditorChange = ::updateActiveContent,
        onCursorChange = ::updateCursor,
        onSave = ::saveActiveTab,
        onRunBuild = ::runBuild,
        onToggleBottomPanel = ::toggleBottomPanel,
        onSelectBottomPanel = ::selectBottomPanel,
        onToggleExplorer = ::toggleExplorer,
        onToggleInspector = ::toggleInspector,
        onOpenCommandPalette = ::openCommandPalette,
        onCloseCommandPalette = ::closeCommandPalette,
        onCommandQueryChange = ::updateCommandQuery,
        onExecuteCommand = ::executeCommand,
        onToggleExtension = ::toggleExtension,
        onCycleTheme = ::cycleTheme,
        onToggleDynamicColor = ::toggleDynamicColor,
        onRefresh = ::refresh,
        onClearTerminal = ::clearTerminal,
        onSelectCompactSection = ::selectCompactSection,
    )

    companion object {
        fun factory(bridge: HikiBridge): ViewModelProvider.Factory = viewModelFactory {
            initializer { IdeViewModel(bridge) }
        }
    }
}
