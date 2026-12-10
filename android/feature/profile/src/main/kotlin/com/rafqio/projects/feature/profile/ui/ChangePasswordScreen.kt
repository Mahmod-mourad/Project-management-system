package com.rafqio.projects.feature.profile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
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
import com.rafqio.projects.feature.profile.domain.PasswordProblem
import com.rafqio.projects.feature.profile.domain.PasswordRules
import com.rafqio.projects.feature.profile.presentation.ChangePasswordEvent
import com.rafqio.projects.feature.profile.presentation.ChangePasswordUiState
import com.rafqio.projects.feature.profile.presentation.ChangePasswordViewModel

@Composable
internal fun ChangePasswordScreen(
    onBack: () -> Unit,
    viewModel: ChangePasswordViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChangePasswordContent(state, viewModel::onEvent, onBack)
}

@Composable
internal fun ChangePasswordContent(
    state: ChangePasswordUiState,
    onEvent: (ChangePasswordEvent) -> Unit,
    onBack: () -> Unit,
) = FormScreen(title = R.string.profile_change_password, onBack = onBack, backEnabled = !state.status.isBusy) {
    // Leaving wouldn't stop a request already sent, only hide how it ended.
    BackHandler(enabled = state.status.isBusy) {}
    PasswordFields(state, onEvent)
    SubmitArea(state.status, R.string.profile_change_password) { onEvent(ChangePasswordEvent.Submit) }
}

@Composable
private fun PasswordFields(
    state: ChangePasswordUiState,
    onEvent: (ChangePasswordEvent) -> Unit,
) {
    val editable = !state.status.isBusy
    val focus = remember { List(FIELD_COUNT) { FocusRequester() } }
    FocusFirstProblem(
        state.failedChecks,
        listOf(state.currentProblem, state.newProblem, state.repeatedProblem).zip(focus),
    )
    SecretTextField(
        value = state.current,
        label = R.string.profile_current_password_label,
        problem = state.currentProblem?.text(),
        enabled = editable,
        onChange = { onEvent(ChangePasswordEvent.CurrentChanged(it)) },
        modifier = Modifier.focusRequester(focus[0]),
    )
    SecretTextField(
        value = state.new,
        label = R.string.profile_new_password_label,
        problem = state.newProblem?.text(),
        enabled = editable,
        onChange = { onEvent(ChangePasswordEvent.NewChanged(it)) },
        modifier = Modifier.focusRequester(focus[1]),
        autofill = ContentType.NewPassword,
    )
    SecretTextField(
        value = state.repeated,
        label = R.string.profile_repeat_password_label,
        problem = state.repeatedProblem?.text(),
        enabled = editable,
        onChange = { onEvent(ChangePasswordEvent.RepeatedChanged(it)) },
        modifier = Modifier.focusRequester(focus[2]),
        onDone = { onEvent(ChangePasswordEvent.Submit) },
        autofill = ContentType.NewPassword,
    )
}

private const val FIELD_COUNT = 3

@Composable
internal fun PasswordProblem.text(): String =
    when (this) {
        PasswordProblem.Required -> stringResource(R.string.profile_problem_password_required)
        PasswordProblem.TooShort ->
            stringResource(R.string.profile_problem_password_short, PasswordRules.MIN_LENGTH)
        PasswordProblem.DoesNotMatch -> stringResource(R.string.profile_problem_password_mismatch)
    }
