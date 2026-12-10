package com.rafqio.projects.feature.auth.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.designsystem.FocusFirstProblem
import com.rafqio.projects.core.designsystem.FormScreen
import com.rafqio.projects.core.designsystem.ProjectsTheme
import com.rafqio.projects.core.designsystem.SubmitArea
import com.rafqio.projects.feature.auth.R
import com.rafqio.projects.feature.auth.domain.FieldProblem
import com.rafqio.projects.feature.auth.presentation.LogInEvent
import com.rafqio.projects.feature.auth.presentation.LogInUiState
import com.rafqio.projects.feature.auth.presentation.LogInViewModel

@Composable
internal fun LogInScreen(viewModel: LogInViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LogInContent(state = state, onEvent = viewModel::onEvent)
}

@Composable
internal fun LogInContent(
    state: LogInUiState,
    onEvent: (LogInEvent) -> Unit,
) = FormScreen(title = R.string.auth_log_in_title) {
    val editable = !state.status.isBusy
    val emailFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    FocusFirstProblem(
        state.failedChecks,
        listOf(
            state.emailProblem to emailFocus,
            state.passwordProblem to passwordFocus,
        ),
    )
    EmailField(state.email, state.emailProblem, editable, Modifier.focusRequester(emailFocus)) {
        onEvent(LogInEvent.EmailChanged(it))
    }
    PasswordField(
        value = state.password,
        problem = state.passwordProblem,
        enabled = editable,
        onChange = { onEvent(LogInEvent.PasswordChanged(it)) },
        onDone = { onEvent(LogInEvent.Submit) },
        modifier = Modifier.focusRequester(passwordFocus),
    )
    SubmitArea(state.status, R.string.auth_log_in_button) { onEvent(LogInEvent.Submit) }
    Text(
        text = stringResource(R.string.auth_no_account),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@PreviewLightDark
@Composable
private fun LogInEditingPreview() =
    ProjectsTheme {
        LogInContent(LogInUiState(email = "nour@example.com"), onEvent = {})
    }

@PreviewLightDark
@Composable
private fun LogInProblemsPreview() =
    ProjectsTheme {
        LogInContent(
            LogInUiState(emailProblem = FieldProblem.Required, passwordProblem = FieldProblem.Required),
            onEvent = {},
        )
    }
