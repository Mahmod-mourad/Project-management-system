package com.rafqio.projects.feature.tasks.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.designsystem.FormTextField
import com.rafqio.projects.core.designsystem.ProjectsTheme
import com.rafqio.projects.core.designsystem.ScreenList
import com.rafqio.projects.feature.tasks.R
import com.rafqio.projects.feature.tasks.presentation.MyTasksEvent
import com.rafqio.projects.feature.tasks.presentation.MyTasksUiState
import com.rafqio.projects.feature.tasks.presentation.MyTasksViewModel
import com.rafqio.projects.feature.tasks.presentation.TasksContent

@Composable
internal fun MyTasksScreen(
    onNewTask: () -> Unit,
    onOpenTask: (String) -> Unit,
    viewModel: MyTasksViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {}
    }
    MyTasksContent(state, viewModel::onEvent, onNewTask, onOpenTask)
}

@Composable
internal fun MyTasksContent(
    state: MyTasksUiState,
    onEvent: (MyTasksEvent) -> Unit,
    onNewTask: () -> Unit = {},
    onOpenTask: (String) -> Unit = {},
) = ScreenList(
    title = stringResource(R.string.tasks_title),
    refreshing = state.refreshing,
    onRefresh = { onEvent(MyTasksEvent.Refresh) },
) {
    item {
        Button(onClick = onNewTask, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.tasks_new_title))
        }
    }
    item {
        FormTextField(
            value = state.search,
            label = R.string.tasks_search_label,
            problem = null,
            enabled = true,
            onChange = { onEvent(MyTasksEvent.SearchChanged(it)) },
        )
    }
    when (val content = state.content) {
        is TasksContent.Tasks -> {
            state.notice?.let { item { OldList(it) } }
            items(content.tasks, key = { it.id }) { TaskCard(it) { onOpenTask(it.id) } }
            if (state.canLoadMore && state.search.isBlank()) {
                item { LoadMore(state.loadingMore, state.loadMoreError) { onEvent(MyTasksEvent.LoadMore) } }
            }
        }
        else -> item { Placeholder(content) { onEvent(MyTasksEvent.Refresh) } }
    }
}

@Composable
private fun OldList(reason: Int) =
    Text(
        text = stringResource(R.string.tasks_showing_saved, stringResource(reason)),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )

@PreviewLightDark
@Composable
private fun EmptyPreview() =
    ProjectsTheme { MyTasksContent(MyTasksUiState(content = TasksContent.Empty), onEvent = {}) }
