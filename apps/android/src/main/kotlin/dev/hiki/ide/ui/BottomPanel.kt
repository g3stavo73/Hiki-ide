package dev.hiki.ide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.hiki.ide.R
import dev.hiki.ide.data.Problem
import dev.hiki.ide.data.ProblemSeverity
import dev.hiki.ide.data.TerminalEntry
import dev.hiki.ide.data.TerminalTone

@Composable
fun BottomPanel(
    state: IdeUiState,
    actions: IdeActions,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .fillMaxSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PanelChip(
                selected = state.bottomPanel == BottomPanel.Terminal,
                icon = { Icon(Icons.Outlined.Terminal, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = stringResource(R.string.terminal_title),
                onClick = { actions.onSelectBottomPanel(BottomPanel.Terminal) },
            )
            PanelChip(
                selected = state.bottomPanel == BottomPanel.Problems,
                icon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = "${stringResource(R.string.problems_title)} ${state.problems.size}",
                onClick = { actions.onSelectBottomPanel(BottomPanel.Problems) },
            )
            PanelChip(
                selected = state.bottomPanel == BottomPanel.Build,
                icon = { Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = stringResource(R.string.build_title),
                onClick = { actions.onSelectBottomPanel(BottomPanel.Build) },
            )
            Spacer(modifier = Modifier.weight(1f))
            if (state.bottomPanel == BottomPanel.Terminal) {
                IconButton(onClick = actions.onClearTerminal) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.action_clear),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (!expanded) {
                IconButton(onClick = actions.onToggleBottomPanel) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_close),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        HorizontalDivider()
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (state.bottomPanel) {
                BottomPanel.Terminal -> TerminalContent(state.terminal)
                BottomPanel.Problems -> ProblemsContent(state.problems, actions)
                BottomPanel.Build -> BuildContent(state, actions)
            }
        }
    }
}

@Composable
private fun PanelChip(
    selected: Boolean,
    icon: @Composable () -> Unit,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        icon()
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun TerminalContent(entries: List<TerminalEntry>) {
    if (entries.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.terminal_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    val listState = rememberLazyListState()
    LaunchedEffect(entries.size) {
        listState.animateScrollToItem(entries.lastIndex)
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        itemsIndexed(entries) { _, entry ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (entry.tone == TerminalTone.Prompt) "›" else " ",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = entry.text,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = terminalColor(entry.tone),
                )
            }
        }
    }
}

@Composable
private fun terminalColor(tone: TerminalTone): Color = when (tone) {
    TerminalTone.Prompt -> MaterialTheme.colorScheme.primary
    TerminalTone.Output -> MaterialTheme.colorScheme.onSurface
    TerminalTone.Success -> MaterialTheme.colorScheme.tertiary
    TerminalTone.Warning -> Color(0xFFE0A030)
    TerminalTone.Error -> MaterialTheme.colorScheme.error
    TerminalTone.Muted -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun ProblemsContent(problems: List<Problem>, actions: IdeActions) {
    if (problems.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.problems_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    ) {
        items(problems) { problem ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { actions.onOpenFile(problem.path) }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = when (problem.severity) {
                        ProblemSeverity.Error -> Icons.Outlined.ErrorOutline
                        ProblemSeverity.Warning -> Icons.Outlined.WarningAmber
                        ProblemSeverity.Info -> Icons.Outlined.Info
                    },
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = when (problem.severity) {
                        ProblemSeverity.Error -> MaterialTheme.colorScheme.error
                        ProblemSeverity.Warning -> Color(0xFFE0A030)
                        ProblemSeverity.Info -> MaterialTheme.colorScheme.primary
                    },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = problem.message,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${problem.path}:${problem.line}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun BuildContent(state: IdeUiState, actions: IdeActions) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                imageVector = when (state.build.status) {
                    BuildStatus.Succeeded -> Icons.Outlined.CheckCircle
                    BuildStatus.Failed -> Icons.Outlined.ErrorOutline
                    else -> Icons.Outlined.Build
                },
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = when (state.build.status) {
                    BuildStatus.Succeeded -> MaterialTheme.colorScheme.tertiary
                    BuildStatus.Failed -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.primary
                },
            )
            Text(
                text = when (state.build.status) {
                    BuildStatus.Idle -> stringResource(R.string.build_idle)
                    BuildStatus.Running -> stringResource(R.string.build_running)
                    BuildStatus.Succeeded -> stringResource(R.string.build_success)
                    BuildStatus.Failed -> stringResource(R.string.build_failure)
                },
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${(state.build.progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { state.build.progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = state.build.message.ifBlank { stringResource(R.string.build_hint) },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Button(onClick = actions.onRunBuild, enabled = state.build.status != BuildStatus.Running) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.build_run))
        }
    }
}
