package com.rafqio.projects.feature.projects.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.common.CachedState
import com.rafqio.projects.core.designsystem.ScreenList
import com.rafqio.projects.core.designsystem.SecondaryButton
import com.rafqio.projects.core.designsystem.Spacing
import com.rafqio.projects.core.designsystem.cached
import com.rafqio.projects.feature.projects.R
import com.rafqio.projects.feature.projects.domain.ProjectDetail
import com.rafqio.projects.feature.projects.presentation.ProjectDetailViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun ProjectDetailScreen(
    onBack: () -> Unit,
    onOpenTask: (String) -> Unit,
    onEdit: () -> Unit,
    viewModel: ProjectDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    ProjectDetailContent(state, viewModel::refresh, onBack, onOpenTask, onEdit.takeIf { viewModel.canManage })
}

@Composable
internal fun ProjectDetailContent(
    state: CachedState<ProjectDetail>,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onOpenTask: (String) -> Unit = {},
    onEdit: (() -> Unit)? = null,
) = ScreenList(
    title = state.data?.name ?: stringResource(R.string.projects_detail_title),
    refreshing = state.refreshing && state.data != null,
    onRefresh = onRefresh,
    onBack = onBack,
) {
    cached(state, onRefresh) { project ->
        onEdit?.let { item { SecondaryButton(onClick = it) { Text(stringResource(R.string.projects_edit_title)) } } }
        detail(project, onOpenTask)
    }
}

private fun LazyListScope.detail(
    project: ProjectDetail,
    onOpenTask: (String) -> Unit,
) {
    item { Overview(project) }
    item { Section(R.string.projects_team) }
    if (project.team.isEmpty()) item { Text(stringResource(R.string.projects_no_team)) }
    items(project.team) { Text(it) }
    item { Section(R.string.projects_tasks) }
    if (project.tasks.isEmpty()) item { Text(stringResource(R.string.projects_no_tasks)) }
    items(project.tasks, key = { it.id }) { task ->
        Card(onClick = { onOpenTask(task.id) }, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(Spacing.md)) {
                Text(task.title)
                if (task.done) {
                    Text(
                        text = stringResource(R.string.projects_task_done),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Overview(project: ProjectDetail) =
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(stringResource(project.status.label()), color = MaterialTheme.colorScheme.onSurfaceVariant)
        project.startDate?.let { Text(stringResource(R.string.projects_starts, it.shown())) }
        project.endDate?.let { Text(stringResource(R.string.projects_ends, it.shown())) }
        project.description?.let { Text(it) }
        Text(
            stringResource(
                R.string.projects_progress,
                project.completedTasks,
                project.totalTasks,
                project.completionPercent,
            ),
        )
        LinearProgressIndicator(
            progress = { project.completionPercent / PERCENT },
            modifier = Modifier.fillMaxWidth(),
        )
    }

@Composable
private fun Section(title: Int) =
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )

private fun LocalDate.shown(): String = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(this)

private const val PERCENT = 100f
