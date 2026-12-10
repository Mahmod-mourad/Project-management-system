package com.rafqio.projects.feature.projects.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.common.CachedState
import com.rafqio.projects.core.designsystem.FormTextField
import com.rafqio.projects.core.designsystem.ScreenList
import com.rafqio.projects.core.designsystem.SecondaryButton
import com.rafqio.projects.core.designsystem.Spacing
import com.rafqio.projects.core.designsystem.cached
import com.rafqio.projects.core.designsystem.loadMessage
import com.rafqio.projects.feature.projects.R
import com.rafqio.projects.feature.projects.domain.ProjectList
import com.rafqio.projects.feature.projects.domain.ProjectSummary
import com.rafqio.projects.feature.projects.presentation.ProjectsUiState
import com.rafqio.projects.feature.projects.presentation.ProjectsViewModel

@Composable
internal fun ProjectsScreen(
    onOpen: (String) -> Unit,
    onNew: () -> Unit,
    viewModel: ProjectsViewModel = hiltViewModel(),
) {
    val list by viewModel.list.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        ProjectsActions(
            viewModel::onSearch,
            viewModel::onRefresh,
            viewModel::onLoadMore,
            onOpen,
            onNew.takeIf { viewModel.canManage },
        )
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {}
    }
    ProjectsContent(list, state, actions)
}

@Composable
internal fun ProjectsContent(
    list: CachedState<ProjectList>,
    state: ProjectsUiState,
    actions: ProjectsActions,
) = ScreenList(
    title = stringResource(R.string.projects_title),
    refreshing = (state.found ?: list).let { it.refreshing && it.data != null },
    onRefresh = actions.onRefresh,
) {
    actions.onNew?.let { onNew ->
        item {
            Button(onClick = onNew, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.projects_new_title))
            }
        }
    }
    item {
        FormTextField(
            value = state.search,
            label = R.string.projects_search_label,
            problem = null,
            enabled = true,
            onChange = actions.onSearch,
        )
    }
    val found = state.found
    if (found != null) {
        cached(found, actions.onRefresh) { projects ->
            if (projects.isEmpty()) item { Text(stringResource(R.string.projects_nothing_found)) }
            rows(projects, actions.onOpen)
        }
    } else {
        cached(list, actions.onRefresh) { saved ->
            if (saved.projects.isEmpty()) item { Text(stringResource(R.string.projects_empty)) }
            rows(saved.projects, actions.onOpen)
            if (saved.hasMore) item { More(state, list.refreshing, actions.onLoadMore) }
        }
    }
}

private fun LazyListScope.rows(
    projects: List<ProjectSummary>,
    onOpen: (String) -> Unit,
) = items(projects, key = { it.id }) { ProjectCard(it) { onOpen(it.id) } }

@Composable
private fun ProjectCard(
    project: ProjectSummary,
    onClick: () -> Unit,
) = Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        Text(project.name, style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(project.status.label()),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.projects_counts, project.tasks, project.members),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun More(
    state: ProjectsUiState,
    refreshing: Boolean,
    onLoadMore: () -> Unit,
) = Column {
    state.loadMoreError?.let { Text(stringResource(it.loadMessage()), color = MaterialTheme.colorScheme.error) }
    SecondaryButton(
        onClick = onLoadMore,
        enabled = !state.loadingMore && !refreshing,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.projects_load_more))
    }
}
