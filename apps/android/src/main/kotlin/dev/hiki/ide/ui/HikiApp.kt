package dev.hiki.ide.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.hiki.ide.R

/** Adaptive IDE shell: compact bottom navigation or an expanded multi-pane layout. */
@Composable
fun HikiApp(
    state: IdeUiState,
    actions: IdeActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val compact = maxWidth < 840.dp
            val showInspector = maxWidth >= 1200.dp
            if (compact) {
                CompactShell(state = state, actions = actions)
            } else {
                ExpandedShell(state = state, actions = actions, showInspector = showInspector)
            }
        }
        if (state.isCommandPaletteOpen) {
            CommandPalette(state = state, actions = actions)
        }
        if (state.isNewProjectDialogOpen) {
            NewProjectDialog(
                onDismiss = actions.onDismissNewProject,
                onCreate = actions.onCreateProject,
            )
        }
    }
}

@Composable
private fun CompactShell(state: IdeUiState, actions: IdeActions) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { IdeTopBar(state = state, actions = actions, compact = true) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                NavigationBarItem(
                    selected = state.compactSection == CompactSection.Explorer,
                    onClick = { actions.onSelectCompactSection(CompactSection.Explorer) },
                    icon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_explorer)) },
                )
                NavigationBarItem(
                    selected = state.compactSection == CompactSection.Editor,
                    onClick = { actions.onSelectCompactSection(CompactSection.Editor) },
                    icon = { Icon(Icons.Outlined.Code, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_editor)) },
                )
                NavigationBarItem(
                    selected = state.compactSection == CompactSection.Terminal,
                    onClick = { actions.onSelectCompactSection(CompactSection.Terminal) },
                    icon = { Icon(Icons.Outlined.Terminal, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_terminal)) },
                )
                NavigationBarItem(
                    selected = state.compactSection == CompactSection.Inspector,
                    onClick = { actions.onSelectCompactSection(CompactSection.Inspector) },
                    icon = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_inspector)) },
                )
            }
        },
    ) { innerPadding ->
        Crossfade(
            targetState = state.compactSection,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            label = "compact-section",
        ) { section ->
            when (section) {
                CompactSection.Explorer -> ExplorerPane(state, actions, Modifier.fillMaxSize())
                CompactSection.Editor -> EditorPane(
                    state = state,
                    actions = actions,
                    modifier = Modifier.fillMaxSize(),
                    showBottomPanel = false,
                    compactStatusBar = true,
                )

                CompactSection.Terminal -> BottomPanel(
                    state = state,
                    actions = actions,
                    modifier = Modifier.fillMaxSize(),
                    expanded = true,
                )

                CompactSection.Inspector -> InspectorPane(state, actions, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun ExpandedShell(
    state: IdeUiState,
    actions: IdeActions,
    showInspector: Boolean,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        IdeTopBar(state = state, actions = actions, compact = false)
        Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail(
                modifier = Modifier.fillMaxHeight(),
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                NavigationRailItem(
                    selected = state.isExplorerVisible,
                    onClick = actions.onToggleExplorer,
                    icon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_explorer)) },
                )
                NavigationRailItem(
                    selected = state.isInspectorVisible,
                    onClick = actions.onToggleInspector,
                    icon = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_inspector)) },
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = actions.onOpenCommandPalette) {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.action_command_palette),
                    )
                }
                IconButton(onClick = actions.onCycleTheme) {
                    Icon(
                        Icons.Outlined.Palette,
                        contentDescription = stringResource(R.string.action_theme),
                    )
                }
            }
            VerticalRule()
            if (state.isExplorerVisible) {
                ExplorerPane(
                    state = state,
                    actions = actions,
                    modifier = Modifier
                        .width(288.dp)
                        .fillMaxHeight(),
                )
                VerticalRule()
            }
            EditorPane(
                state = state,
                actions = actions,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            if (state.isInspectorVisible && showInspector) {
                VerticalRule()
                InspectorPane(
                    state = state,
                    actions = actions,
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
internal fun VerticalRule() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    )
}
