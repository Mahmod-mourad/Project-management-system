package com.rafqio.projects.feature.tasks.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.designsystem.FormTextField
import com.rafqio.projects.core.designsystem.ProjectsTheme
import com.rafqio.projects.core.designsystem.Spacing
import com.rafqio.projects.feature.tasks.R
import com.rafqio.projects.feature.tasks.presentation.MyTasksEvent
import com.rafqio.projects.feature.tasks.presentation.MyTasksUiState
import com.rafqio.projects.feature.tasks.presentation.MyTasksViewModel
import com.rafqio.projects.feature.tasks.presentation.TasksContent

@Composable
internal fun MyTasksScreen(viewModel: MyTasksViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MyTasksContent(state, viewModel::onEvent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MyTasksContent(
    state: MyTasksUiState,
    onEvent: (MyTasksEvent) -> Unit,
) = Scaffold { padding ->
    Column(
        modifier = Modifier.fillMaxSize().padding(padding),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Header(state, onEvent)
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { onEvent(MyTasksEvent.Refresh) },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                when (val content = state.content) {
                    is TasksContent.Tasks -> {
                        items(content.tasks, key = { it.id }) { TaskCard(it) }
                        if (state.canLoadMore && state.search.isBlank()) {
                            item { LoadMore(state.loadingMore) { onEvent(MyTasksEvent.LoadMore) } }
                        }
                    }
                    else -> item { Placeholder(content) { onEvent(MyTasksEvent.Refresh) } }
                }
            }
        }
    }
}

@Composable
private fun Header(
    state: MyTasksUiState,
    onEvent: (MyTasksEvent) -> Unit,
) = Column(
    modifier = Modifier.padding(start = Spacing.md, end = Spacing.md, top = Spacing.md),
    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
) {
    Text(
        text = stringResource(R.string.tasks_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.semantics { heading() },
    )
    FormTextField(
        value = state.search,
        label = R.string.tasks_search_label,
        problem = null,
        enabled = true,
        onChange = { onEvent(MyTasksEvent.SearchChanged(it)) },
    )
    state.notice?.let {
        if (state.content is TasksContent.Tasks) {
            Text(
                text = stringResource(R.string.tasks_showing_saved, stringResource(it)),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun EmptyPreview() =
    ProjectsTheme { MyTasksContent(MyTasksUiState(content = TasksContent.Empty), onEvent = {}) }
