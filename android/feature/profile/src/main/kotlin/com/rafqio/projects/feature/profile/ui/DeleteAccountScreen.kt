package com.rafqio.projects.feature.profile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.designsystem.FocusFirstProblem
import com.rafqio.projects.core.designsystem.FormScreen
import com.rafqio.projects.core.designsystem.SecretTextField
import com.rafqio.projects.core.designsystem.SubmitArea
import com.rafqio.projects.feature.profile.R
import com.rafqio.projects.feature.profile.presentation.DeleteAccountUiState
import com.rafqio.projects.feature.profile.presentation.DeleteAccountViewModel

@Composable
internal fun DeleteAccountScreen(
    onBack: () -> Unit,
    viewModel: DeleteAccountViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DeleteAccountContent(state, viewModel::onPasswordChanged, viewModel::onSubmit, onBack)
}

@Composable
internal fun DeleteAccountContent(
    state: DeleteAccountUiState,
    onPasswordChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) = FormScreen(title = R.string.profile_delete_account, onBack = onBack, backEnabled = !state.status.isBusy) {
    // Leaving wouldn't stop a request already sent, only hide how it ended.
    BackHandler(enabled = state.status.isBusy) {}
    val focus = remember { FocusRequester() }
    FocusFirstProblem(state.failedChecks, listOf(state.problem to focus))
    Text(stringResource(R.string.profile_delete_warning))
    SecretTextField(
        value = state.password,
        label = R.string.profile_current_password_label,
        problem = state.problem?.text(),
        enabled = !state.status.isBusy,
        onChange = onPasswordChanged,
        modifier = Modifier.focusRequester(focus),
        // No keyboard shortcut for this one: deleting takes a tap on the button.
        onDone = null,
    )
    SubmitArea(state.status, R.string.profile_delete_confirm, destructive = true, onSubmit = onSubmit)
}
