package com.rafqio.projects.feature.profile.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.designsystem.FormScreen
import com.rafqio.projects.core.designsystem.ProjectsTheme
import com.rafqio.projects.feature.profile.R
import com.rafqio.projects.feature.profile.presentation.ProfileContent
import com.rafqio.projects.feature.profile.presentation.ProfileEvent
import com.rafqio.projects.feature.profile.presentation.ProfileUiState
import com.rafqio.projects.feature.profile.presentation.ProfileViewModel

@Composable
internal fun ProfileScreen(
    onChangePassword: () -> Unit,
    onDeleteAccount: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ProfileScreenContent(state, viewModel::onEvent, onChangePassword, onDeleteAccount)
}

@Composable
internal fun ProfileScreenContent(
    state: ProfileUiState,
    onEvent: (ProfileEvent) -> Unit,
    onChangePassword: () -> Unit,
    onDeleteAccount: () -> Unit,
) = FormScreen(title = R.string.profile_title) {
    when (val content = state.content) {
        ProfileContent.Loading -> CircularProgressIndicator()
        is ProfileContent.Failed -> {
            Text(stringResource(content.message), color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = { onEvent(ProfileEvent.Retry) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.profile_retry))
            }
        }
        is ProfileContent.Ready -> {
            ProfileForm(content, onEvent)
            OrganisationCard(content.organisation)
            OutlinedButton(onClick = onChangePassword, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.profile_change_password))
            }
        }
    }
    // Outside the when: someone who is offline can still sign out.
    OutlinedButton(
        onClick = { onEvent(ProfileEvent.SignOut) },
        enabled = !state.signingOut,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.profile_sign_out))
    }
    if (state.content is ProfileContent.Ready) {
        TextButton(onClick = onDeleteAccount) {
            Text(stringResource(R.string.profile_delete_account), color = MaterialTheme.colorScheme.error)
        }
    }
}

@PreviewLightDark
@Composable
private fun ProfileFailedPreview() =
    ProjectsTheme {
        ProfileScreenContent(
            ProfileUiState(ProfileContent.Failed(R.string.profile_error_offline)),
            onEvent = {},
            onChangePassword = {},
            onDeleteAccount = {},
        )
    }
