package com.rafqio.projects.feature.projects.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.designsystem.FormScreen
import com.rafqio.projects.core.designsystem.LoadFailed
import com.rafqio.projects.core.designsystem.Spinner
import com.rafqio.projects.core.designsystem.SubmitArea
import com.rafqio.projects.feature.projects.R
import com.rafqio.projects.feature.projects.presentation.ProjectFormUiState
import com.rafqio.projects.feature.projects.presentation.ProjectFormViewModel

@Composable
internal fun ProjectFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: ProjectFormViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val leave by rememberUpdatedState(onSaved)
    LaunchedEffect(viewModel) { viewModel.saved.collect { leave() } }
    ProjectFormContent(state, ProjectFormActions(viewModel::edit, viewModel::submit, viewModel::load, onBack))
}

@Composable
internal fun ProjectFormContent(
    state: ProjectFormUiState,
    actions: ProjectFormActions,
) = FormScreen(
    title = if (state.isNew) R.string.projects_new_title else R.string.projects_edit_title,
    onBack = actions.onBack,
    backEnabled = !state.status.isBusy,
) {
    // Leaving wouldn't stop a request already sent, only hide how it ended.
    BackHandler(enabled = state.status.isBusy) {}
    val draft = state.draft
    val loadError = state.loadError
    when {
        draft != null -> {
            ProjectFields(state, draft, actions.onEdit)
            SubmitArea(state.status, R.string.projects_save, onSubmit = actions.onSubmit)
        }
        loadError != null -> LoadFailed(loadError, actions.onRetry)
        else -> Spinner()
    }
}
