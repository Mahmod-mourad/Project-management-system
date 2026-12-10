package com.rafqio.projects.feature.profile.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.designsystem.FormScreen
import com.rafqio.projects.core.designsystem.ProjectsTheme
import com.rafqio.projects.core.designsystem.SecondaryButton
import com.rafqio.projects.feature.profile.R
import com.rafqio.projects.feature.profile.presentation.ProfileContent
import com.rafqio.projects.feature.profile.presentation.ProfileEvent
import com.rafqio.projects.feature.profile.presentation.ProfileUiState
import com.rafqio.projects.feature.profile.presentation.ProfileViewModel

@Composable
internal fun ProfileScreen(
    privacyUrl: String,
    onChangePassword: () -> Unit,
    onDeleteAccount: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ProfileScreenContent(state, viewModel::onEvent, onChangePassword, onDeleteAccount, privacyUrl)
}

@Composable
internal fun ProfileScreenContent(
    state: ProfileUiState,
    onEvent: (ProfileEvent) -> Unit,
    onChangePassword: () -> Unit,
    onDeleteAccount: () -> Unit,
    privacyUrl: String = "",
) = FormScreen(title = R.string.profile_title) {
    when (val content = state.content) {
        ProfileContent.Loading -> {
            val loading = stringResource(R.string.profile_loading)
            CircularProgressIndicator(Modifier.semantics { contentDescription = loading })
        }
        is ProfileContent.Failed -> {
            Text(
                text = stringResource(content.message),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            SecondaryButton(onClick = { onEvent(ProfileEvent.Retry) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.profile_retry))
            }
        }
        is ProfileContent.Ready -> {
            ProfileForm(content, onEvent)
            OrganisationCard(content.organisation)
            SecondaryButton(onClick = onChangePassword, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.profile_change_password))
            }
        }
    }
    // Outside the when: someone who is offline can still sign out.
    SecondaryButton(
        onClick = { onEvent(ProfileEvent.SignOut) },
        enabled = !state.signingOut,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.profile_sign_out))
    }
    PrivacyLink(privacyUrl)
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
