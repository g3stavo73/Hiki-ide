package dev.hiki.ide.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.hiki.ide.LocalAppContainer
import dev.hiki.ide.R
import dev.hiki.ide.data.ProjectSummary
import dev.hiki.ide.editor.Language
import dev.hiki.ide.ui.editor.components.CodeEditor
import dev.hiki.ide.ui.editor.components.DeleteDialog
import dev.hiki.ide.ui.editor.components.EditorTabs
import dev.hiki.ide.ui.editor.components.FileTreePane
import dev.hiki.ide.ui.editor.components.NewEntryDialog
import dev.hiki.ide.ui.editor.components.QuickOpenDialog
import dev.hiki.ide.ui.editor.components.RenameDialog
import dev.hiki.ide.ui.editor.components.TerminalPane
import dev.hiki.ide.ui.editor.components.UnsavedChangesDialog
import dev.hiki.ide.ui.theme.HikiTheme

/** Callbacks of the IDE surface, kept in one holder so screens stay stateless. */
@androidx.compose.runtime.Stable
class EditorActions(
    val back: () -> Unit = {},
    val toggleTree: () -> Unit = {},
    val setTreeVisible: (Boolean) -> Unit = {},
    val openFile: (String) -> Unit = {},
    val toggleDirectory: (String) -> Unit = {},
    val selectTab: (String) -> Unit = {},
    val closeTab: (String) -> Unit = {},
    val onTextChange: (String) -> Unit = {},
    val save: () -> Unit = {},
    val saveAll: () -> Unit = {},
    val refresh: () -> Unit = {},
    val createFile: (String, String) -> Unit = { _, _ -> },
    val createFolder: (String, String) -> Unit = { _, _ -> },
    val requestRename: (String) -> Unit = {},
    val confirmRename: (String) -> Unit = {},
    val requestDelete: (String) -> Unit = {},
    val confirmDelete: () -> Unit = {},
    val cancelDialog: () -> Unit = {},
    val confirmClose: (Boolean) -> Unit = {},
    val toggleTerminal: () -> Unit = {},
    val runCommand: (String) -> Unit = {},
    val runBuild: () -> Unit = {},
    val stopCommand: () -> Unit = {},
    val clearTerminal: () -> Unit = {},
    val openQuickOpen: () -> Unit = {},
    val closeQuickOpen: () -> Unit = {},
    val quickOpenQuery: (String) -> Unit = {},
)

/** Connects the IDE surface to its view model and snackbar. */
@Composable
fun EditorRoute(projectId: String, onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel: EditorViewModel = viewModel(
        key = "editor-$projectId",
        factory = EditorViewModel.factory(
            projectId = projectId,
            repository = container.projectRepository,
            workspaces = container.workspaces,
            runner = container.commandRunner,
        ),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val message = state.message

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeMessage()
        }
    }

    val actions = remember(viewModel) {
        EditorActions(
            back = onBack,
            toggleTree = viewModel::toggleTree,
            setTreeVisible = viewModel::setTreeVisible,
            openFile = viewModel::openFile,
            toggleDirectory = viewModel::toggleDirectory,
            selectTab = viewModel::selectFile,
            closeTab = viewModel::requestClose,
            onTextChange = viewModel::updateActiveText,
            save = viewModel::save,
            saveAll = viewModel::saveAll,
            refresh = viewModel::refresh,
            createFile = viewModel::createFile,
            createFolder = viewModel::createDirectory,
            requestRename = viewModel::requestRename,
            confirmRename = viewModel::confirmRename,
            requestDelete = viewModel::requestDelete,
            confirmDelete = viewModel::confirmDelete,
            cancelDialog = {
                viewModel.cancelRename()
                viewModel.cancelDelete()
                viewModel.cancelClose()
            },
            confirmClose = viewModel::confirmClose,
            toggleTerminal = viewModel::toggleTerminal,
            runCommand = viewModel::runCommand,
            runBuild = viewModel::runBuildScript,
            stopCommand = viewModel::stopCommand,
            clearTerminal = viewModel::clearTerminal,
            openQuickOpen = viewModel::openQuickOpen,
            closeQuickOpen = viewModel::closeQuickOpen,
            quickOpenQuery = viewModel::onQuickOpenQueryChange,
        )
    }

    EditorScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        actions = actions,
    )
}

/** The IDE workspace: explorer, tabbed editor and integrated shell. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    state: EditorUiState,
    snackbarHostState: SnackbarHostState,
    actions: EditorActions,
    modifier: Modifier = Modifier,
) {
    var newEntry by remember { mutableStateOf<NewEntryRequest?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compact = maxWidth < WIDE_LAYOUT_WIDTH

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = state.project?.name ?: stringResource(R.string.editor_workspace_title),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (state.rootPath.isNotEmpty()) {
                                Text(
                                    text = state.rootPath,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = actions.back) {
                            Icon(
                                painter = painterResource(R.drawable.ic_arrow_back),
                                contentDescription = stringResource(R.string.back_action),
                            )
                        }
                    },
                    actions = {
                        if (compact) {
                            IconButton(onClick = actions.toggleTree) {
                                Icon(
                                    painter = painterResource(
                                        if (state.treeVisible) R.drawable.ic_code else R.drawable.ic_folder,
                                    ),
                                    contentDescription = stringResource(R.string.editor_toggle_explorer),
                                )
                            }
                        }
                        IconButton(onClick = actions.save) {
                            Icon(
                                painter = painterResource(R.drawable.ic_save),
                                contentDescription = stringResource(R.string.editor_save),
                                tint = if (state.active?.isDirty == true) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        IconButton(onClick = actions.openQuickOpen) {
                            Icon(
                                painter = painterResource(R.drawable.ic_search),
                                contentDescription = stringResource(R.string.editor_quick_open),
                            )
                        }
                        IconButton(onClick = actions.runBuild) {
                            Icon(
                                painter = painterResource(R.drawable.ic_play_arrow),
                                contentDescription = stringResource(R.string.editor_run_build),
                            )
                        }
                        IconButton(onClick = actions.toggleTerminal) {
                            Icon(
                                painter = painterResource(R.drawable.ic_terminal),
                                contentDescription = stringResource(R.string.editor_terminal),
                                tint = if (state.terminalOpen) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        EditorOverflowMenu(actions = actions, onNewFile = { newEntry = NewEntryRequest("", false) })
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { padding ->
            when {
                state.isLoading -> Box(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                state.project == null -> Box(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.project_not_found),
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                        )
                        TextButton(onClick = actions.back) {
                            Text(stringResource(R.string.back_action))
                        }
                    }
                }

                else -> Row(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .onPreviewKeyEvent { event -> handleShortcut(event, state, actions) },
                ) {
                    if (compact) {
                        if (state.treeVisible) {
                            FileTreePaneHost(
                                state = state,
                                actions = actions,
                                onOpenFile = { path ->
                                    actions.openFile(path)
                                    actions.setTreeVisible(false)
                                },
                            ) { newEntry = it }
                        } else {
                            EditorPane(state, actions, Modifier.fillMaxSize())
                        }
                    } else {
                        if (state.treeVisible) {
                            FileTreePaneHost(state, actions, Modifier.width(EXPLORER_WIDTH)) { newEntry = it }
                            VerticalDivider()
                        }
                        EditorPane(state, actions, Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (state.quickOpenVisible) {
        QuickOpenDialog(
            query = state.quickOpenQuery,
            results = state.quickOpenResults,
            onQueryChange = actions.quickOpenQuery,
            onSelect = { path ->
                actions.closeQuickOpen()
                actions.openFile(path)
            },
            onDismiss = actions.closeQuickOpen,
        )
    }

    state.pendingRename?.let { path ->
        RenameDialog(
            currentName = path.substringAfterLast('/'),
            onConfirm = actions.confirmRename,
            onDismiss = actions.cancelDialog,
        )
    }

    state.pendingDelete?.let { path ->
        DeleteDialog(
            name = path.substringAfterLast('/'),
            onConfirm = actions.confirmDelete,
            onDismiss = actions.cancelDialog,
        )
    }

    state.pendingClose?.let { path ->
        UnsavedChangesDialog(
            name = path.substringAfterLast('/'),
            onSave = { actions.confirmClose(true) },
            onDiscard = { actions.confirmClose(false) },
            onCancel = actions.cancelDialog,
        )
    }

    newEntry?.let { request ->
        NewEntryDialog(
            title = stringResource(
                if (request.directory) R.string.editor_new_folder_title else R.string.editor_new_file_title,
            ),
            onConfirm = { name ->
                if (request.directory) {
                    actions.createFolder(request.parent, name)
                } else {
                    actions.createFile(request.parent, name)
                }
                newEntry = null
            },
            onDismiss = { newEntry = null },
        )
    }
}

@Composable
private fun FileTreePaneHost(
    state: EditorUiState,
    actions: EditorActions,
    modifier: Modifier = Modifier,
    onOpenFile: (String) -> Unit = actions.openFile,
    onNewEntry: (NewEntryRequest) -> Unit = {},
) {
    FileTreePane(
        state = state,
        onOpenFile = onOpenFile,
        onToggleDirectory = actions.toggleDirectory,
        onCreateFile = { parent -> onNewEntry(NewEntryRequest(parent, false)) },
        onCreateFolder = { parent -> onNewEntry(NewEntryRequest(parent, true)) },
        onRename = actions.requestRename,
        onDelete = actions.requestDelete,
        onRefresh = actions.refresh,
        modifier = modifier,
    )
}

@Composable
private fun EditorPane(
    state: EditorUiState,
    actions: EditorActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        EditorTabs(
            files = state.openFiles,
            activePath = state.activePath,
            onSelect = actions.selectTab,
            onClose = actions.closeTab,
        )
        Box(modifier = Modifier.weight(1f)) {
            val active = state.active
            if (active == null) {
                EmptyEditor()
            } else {
                CodeEditor(
                    text = active.text,
                    language = active.language,
                    onTextChange = actions.onTextChange,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        HorizontalDivider()
        EditorStatusBar(state)
        if (state.terminalOpen) {
            TerminalPane(
                entries = state.terminal,
                isRunning = state.isRunning,
                onRun = actions.runCommand,
                onStop = actions.stopCommand,
                onClear = actions.clearTerminal,
                onClose = actions.toggleTerminal,
            )
        }
    }
}

@Composable
private fun EditorStatusBar(state: EditorUiState) {
    val active = state.active
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = active?.path ?: stringResource(R.string.editor_no_file_title),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (active != null) {
            Text(
                text = stringResource(
                    R.string.editor_line_count,
                    active.text.count { it == '\n' } + 1,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = active.language.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    if (active.isDirty) R.string.editor_modified else R.string.editor_saved,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = if (active.isDirty) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun EmptyEditor() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_description),
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.size(12.dp))
        Text(
            text = stringResource(R.string.editor_no_file_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.editor_no_file_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EditorOverflowMenu(actions: EditorActions, onNewFile: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.editor_more_actions),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.editor_new_file)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_note_add), contentDescription = null) },
                onClick = {
                    expanded = false
                    onNewFile()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.editor_save_all)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_save), contentDescription = null) },
                onClick = {
                    expanded = false
                    actions.saveAll()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.editor_refresh)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_refresh), contentDescription = null) },
                onClick = {
                    expanded = false
                    actions.refresh()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.editor_clear_terminal)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_delete), contentDescription = null) },
                onClick = {
                    expanded = false
                    actions.clearTerminal()
                },
            )
        }
    }
}

private fun handleShortcut(
    event: androidx.compose.ui.input.key.KeyEvent,
    state: EditorUiState,
    actions: EditorActions,
): Boolean {
    if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed) {
        return false
    }
    return when (event.key) {
        Key.S -> {
            if (event.isShiftPressed) actions.saveAll() else actions.save()
            true
        }
        Key.P -> {
            actions.openQuickOpen()
            true
        }
        Key.W -> {
            state.activePath?.let(actions.closeTab)
            true
        }
        Key.B -> {
            actions.toggleTree()
            true
        }
        Key.J -> {
            actions.toggleTerminal()
            true
        }
        else -> false
    }
}

private data class NewEntryRequest(val parent: String, val directory: Boolean)

private val WIDE_LAYOUT_WIDTH = 720.dp
private val EXPLORER_WIDTH = 280.dp

@Preview(showBackground = true, heightDp = 700)
@Composable
private fun EditorScreenPreview() {
    val text = """
        fun main() {
            println("Hello from Hiki IDE")
        }
    """.trimIndent()
    HikiTheme(dynamicColor = false) {
        EditorScreen(
            state = EditorUiState(
                project = ProjectSummary("hiki-demo", "Hiki Demo", "application", "/workspaces/hiki-demo"),
                rootPath = "/storage/emulated/0/Android/data/dev.hiki.ide/files/workspaces/hiki-demo",
                isLoading = false,
                tree = listOf(
                    TreeItem("src", "src", true, 0, true),
                    TreeItem("src/Main.kt", "Main.kt", false, 1, false),
                    TreeItem("README.md", "README.md", false, 0, false),
                ),
                files = listOf("README.md", "src/Main.kt"),
                openFiles = listOf(OpenFile("src/Main.kt", "Main.kt", Language.Kotlin, text, text)),
                activePath = "src/Main.kt",
            ),
            snackbarHostState = remember { SnackbarHostState() },
            actions = EditorActions(),
        )
    }
}
