package dev.hiki.ide.ui.editor.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.hiki.ide.R
import dev.hiki.ide.ui.editor.EditorUiState
import dev.hiki.ide.ui.editor.TreeItem

/** Explorer with inline file actions. */
@Composable
fun FileTreePane(
    state: EditorUiState,
    onOpenFile: (String) -> Unit,
    onToggleDirectory: (String) -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRename: (String) -> Unit,
    onDelete: (String) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.editor_explorer),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onCreateFile("") }) {
                Icon(
                    painter = painterResource(R.drawable.ic_note_add),
                    contentDescription = stringResource(R.string.editor_new_file),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = { onCreateFolder("") }) {
                Icon(
                    painter = painterResource(R.drawable.ic_create_new_folder),
                    contentDescription = stringResource(R.string.editor_new_folder),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(
                    painter = painterResource(R.drawable.ic_refresh),
                    contentDescription = stringResource(R.string.editor_refresh),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        HorizontalDivider()
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(items = state.tree, key = { it.path }) { item ->
                FileTreeRow(
                    item = item,
                    selected = item.path == state.activePath,
                    onOpenFile = onOpenFile,
                    onToggleDirectory = onToggleDirectory,
                    onCreateFile = onCreateFile,
                    onCreateFolder = onCreateFolder,
                    onRename = onRename,
                    onDelete = onDelete,
                )
            }
        }
    }
}

@Composable
private fun FileTreeRow(
    item: TreeItem,
    selected: Boolean,
    onOpenFile: (String) -> Unit,
    onToggleDirectory: (String) -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRename: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    var menuExpanded by remember(item.path) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (item.expanded) 90f else 0f,
        label = "file-tree-chevron",
    )
    val background = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .clickable {
                if (item.isDirectory) onToggleDirectory(item.path) else onOpenFile(item.path)
            }
            .padding(start = (8 + item.depth * 14).dp, end = 2.dp)
            .heightIn(min = 38.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        if (item.isDirectory) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(chevronRotation),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                painter = painterResource(R.drawable.ic_folder),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        } else {
            Spacer(Modifier.width(16.dp))
            Icon(
                painter = painterResource(R.drawable.ic_description),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.weight(1f),
        )
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert),
                    contentDescription = stringResource(R.string.editor_file_actions),
                    modifier = Modifier.size(16.dp),
                )
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                if (item.isDirectory) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.editor_new_file)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_note_add), contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onCreateFile(item.path)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.editor_new_folder)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_create_new_folder),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onCreateFolder(item.path)
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.editor_rename)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_edit), contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onRename(item.path)
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.editor_delete)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_delete), contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onDelete(item.path)
                    },
                )
            }
        }
    }
}
