package com.rafqio.projects.feature.tasks.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.designsystem.FormScreen
import com.rafqio.projects.core.designsystem.SecondaryButton
import com.rafqio.projects.core.designsystem.SubmitArea
import com.rafqio.projects.feature.tasks.R
import com.rafqio.projects.feature.tasks.presentation.TaskFormUiState
import com.rafqio.projects.feature.tasks.presentation.TaskFormViewModel

@Composable
internal fun TaskFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: TaskFormViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val leave by rememberUpdatedState(onSaved)
    LaunchedEffect(viewModel) { viewModel.saved.collect { leave() } }
    TaskFormContent(state, TaskFormActions(viewModel::edit, viewModel::submit, viewModel::load, onBack))
}

@Composable
internal fun TaskFormContent(
    state: TaskFormUiState,
    actions: TaskFormActions,
) = FormScreen(
    title = if (state.isNew) R.string.tasks_new_title else R.string.tasks_edit_title,
    onBack = actions.onBack,
    backEnabled = !state.status.isBusy,
) {
    // Leaving wouldn't stop a request already sent, only hide how it ended.
    BackHandler(enabled = state.status.isBusy) {}
    val draft = state.draft
    val loadError = state.loadError
    when {
        draft != null -> {
            TaskFields(state, draft, actions.onEdit)
            SubmitArea(state.status, R.string.tasks_save, onSubmit = actions.onSubmit)
        }
        loadError != null -> {
            Text(stringResource(loadError))
            SecondaryButton(onClick = actions.onRetry) { Text(stringResource(R.string.tasks_retry)) }
        }
        else -> {
            val loading = stringResource(R.string.tasks_loading)
            CircularProgressIndicator(Modifier.semantics { contentDescription = loading })
        }
    }
}
