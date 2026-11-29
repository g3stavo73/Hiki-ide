package dev.hiki.ide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.hiki.ide.R
import dev.hiki.ide.ui.theme.HikiBrandGradient

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeTopBar(
    state: IdeUiState,
    actions: IdeActions,
    compact: Boolean,
) {
    var projectMenu by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    val project = state.activeProject()
    val activeTab = state.activeTab()

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        navigationIcon = {
            Box(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(HikiBrandGradient),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_hiki_mark),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        title = {
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { projectMenu = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column {
                        Text(
                            text = project?.name ?: stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${state.git.branch}  ·  ${
                                activeTab?.language?.label ?: stringResource(R.string.status_no_file)
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                DropdownMenu(expanded = projectMenu, onDismissRequest = { projectMenu = false }) {
                    state.projects.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.name) },
                            leadingIcon = {
                                Icon(
                                    if (item.id == state.activeProjectId) {
                                        Icons.Outlined.Code
                                    } else {
                                        Icons.Outlined.Folder
                                    },
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                projectMenu = false
                                actions.onSelectProject(item.id)
                            },
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.explorer_new_project)) },
                        leadingIcon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                        onClick = {
                            projectMenu = false
                            actions.onOpenNewProject()
                        },
                    )
                }
            }
        },
        actions = {
            if (!compact) {
                IconButton(
                    onClick = actions.onSave,
                    enabled = activeTab?.isDirty == true,
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = stringResource(R.string.action_save))
                }
                IconButton(onClick = actions.onRunBuild) {
                    Icon(
                        Icons.Outlined.PlayArrow,
                        contentDescription = stringResource(R.string.action_run),
                    )
                }
            }
            IconButton(onClick = actions.onOpenCommandPalette) {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.action_command_palette),
                )
            }
            Box {
                IconButton(onClick = { moreMenu = true }) {
                    Icon(
                        Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.action_more),
                    )
                }
                DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                when (state.themeMode) {
                                    ThemeMode.System -> stringResource(R.string.theme_system)
                                    ThemeMode.Dark -> stringResource(R.string.theme_dark)
                                    ThemeMode.Light -> stringResource(R.string.theme_light)
                                },
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (state.themeMode == ThemeMode.Dark) {
                                    Icons.Outlined.DarkMode
                                } else {
                                    Icons.Outlined.LightMode
                                },
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            moreMenu = false
                            actions.onCycleTheme()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_dynamic_color)) },
                        leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                        onClick = {
                            moreMenu = false
                            actions.onToggleDynamicColor()
                        },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_refresh)) },
                        leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                        onClick = {
                            moreMenu = false
                            actions.onRefresh()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_toggle_inspector)) },
                        leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                        onClick = {
                            moreMenu = false
                            actions.onToggleInspector()
                        },
                    )
                }
            }
        },
    )
}
