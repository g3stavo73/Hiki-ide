package dev.hiki.ide.ui.projects

import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.hiki.ide.LocalAppContainer
import dev.hiki.ide.R
import dev.hiki.ide.data.ProjectSummary
import dev.hiki.ide.ui.theme.HikiTheme
import kotlinx.coroutines.launch

/** Connects the project detail screen to its view model, clipboard and snackbar. */
@Composable
fun ProjectDetailRoute(projectId: String, onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel: ProjectDetailViewModel = viewModel(
        key = "project-$projectId",
        factory = ProjectDetailViewModel.factory(
            projectId = projectId,
            repository = container.projectRepository,
            store = container.localStore,
        ),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboard.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.project_id_copied)

    ProjectDetailScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onNoteChange = viewModel::onNoteChange,
        onCopyId = { id ->
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Hiki project id", id)))
                snackbarHostState.showSnackbar(copiedMessage)
            }
        },
    )
}

/** Stateless project detail screen: metadata plus a debounced local scratchpad. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(
    state: ProjectDetailUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onNoteChange: (String) -> Unit,
    onCopyId: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.project?.name ?: stringResource(R.string.project_detail_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back_action),
                        )
                    }
                },
                actions = {
                    state.project?.let { project ->
                        IconButton(onClick = { onCopyId(project.id) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_content_copy),
                                contentDescription = stringResource(R.string.copy_id_action),
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val project = state.project
        if (project == null) {
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.project_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item { ProjectHeader(project) }
                    item {
                        ScratchpadCard(
                            note = state.note,
                            isSaved = state.isSaved,
                            onNoteChange = onNoteChange,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectHeader(project: ProjectSummary) {
    ElevatedCard(shape = MaterialTheme.shapes.large) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_folder),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Column {
                    Text(text = project.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = project.kind.replaceFirstChar { it.titlecase() },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider()
            MetadataRow(
                label = stringResource(R.string.project_id_label),
                value = project.id,
                monospace = true,
            )
            MetadataRow(
                label = stringResource(R.string.project_root_label),
                value = project.root.ifEmpty { stringResource(R.string.project_root_unknown) },
                monospace = true,
            )
        }
    }
}

@Composable
private fun MetadataRow(label: String, value: String, monospace: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (monospace) {
                MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
            } else {
                MaterialTheme.typography.bodyMedium
            },
        )
    }
}

@Composable
private fun ScratchpadCard(note: String, isSaved: Boolean, onNoteChange: (String) -> Unit) {
    ElevatedCard(shape = MaterialTheme.shapes.large) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_terminal),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.scratchpad_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                SaveStatus(isSaved = isSaved)
            }
            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp),
                placeholder = { Text(stringResource(R.string.scratchpad_hint)) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 22.sp,
                ),
                shape = MaterialTheme.shapes.medium,
            )
        }
    }
}

@Composable
private fun SaveStatus(isSaved: Boolean) {
    AnimatedContent(targetState = isSaved, label = "scratchpad-save-status") { saved ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (saved) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.saved),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                Text(
                    text = stringResource(R.string.saving),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun ProjectDetailScreenPreview() {
    HikiTheme(dynamicColor = false) {
        ProjectDetailScreen(
            state = ProjectDetailUiState(
                project = ProjectSummary(
                    id = "hiki-demo",
                    name = "Hiki Demo",
                    kind = "application",
                    root = "/work/hiki-demo",
                ),
                note = "TODO: wire the editor engine buffer here.",
                isSaved = true,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onNoteChange = {},
            onCopyId = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProjectDetailMissingPreview() {
    HikiTheme(dynamicColor = false) {
        ProjectDetailScreen(
            state = ProjectDetailUiState(),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onNoteChange = {},
            onCopyId = {},
        )
    }
}
