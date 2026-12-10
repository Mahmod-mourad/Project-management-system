package com.rafqio.projects.feature.health.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.designsystem.ProjectsTheme
import com.rafqio.projects.core.designsystem.Spacing
import com.rafqio.projects.feature.health.R
import com.rafqio.projects.feature.health.domain.ServerStatus
import com.rafqio.projects.feature.health.presentation.HealthUiState
import com.rafqio.projects.feature.health.presentation.HealthViewModel

@Composable
internal fun HealthScreen(viewModel: HealthViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HealthContent(state = state, onRetry = viewModel::retry)
}

@Composable
internal fun HealthContent(
    state: HealthUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (state) {
                HealthUiState.Checking -> Progress(R.string.health_checking)
                HealthUiState.Waking -> Progress(R.string.health_waking)
                is HealthUiState.Ready ->
                    Message(if (state.status == ServerStatus.Up) R.string.health_up else R.string.health_degraded)
                is HealthUiState.Error -> {
                    Message(state.message)
                    if (state.canRetry) {
                        Button(onClick = onRetry) { Text(stringResource(R.string.health_retry)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Progress(
    @StringRes message: Int,
) {
    CircularProgressIndicator()
    Message(message)
}

@Composable
private fun Message(
    @StringRes message: Int,
) {
    // Polite live region: TalkBack reads each new status, so a user waiting
    // through a cold start hears "waking", then the result.
    Text(
        text = stringResource(message),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
    )
}

@PreviewLightDark
@Composable
private fun CheckingPreview() = ProjectsTheme { HealthContent(HealthUiState.Checking, onRetry = {}) }

@PreviewLightDark
@Composable
private fun WakingPreview() = ProjectsTheme { HealthContent(HealthUiState.Waking, onRetry = {}) }

@PreviewLightDark
@Composable
private fun ReadyPreview() = ProjectsTheme { HealthContent(HealthUiState.Ready(ServerStatus.Up), onRetry = {}) }

@PreviewLightDark
@Composable
private fun DegradedPreview() =
    ProjectsTheme { HealthContent(HealthUiState.Ready(ServerStatus.Degraded), onRetry = {}) }

@PreviewLightDark
@Preview(fontScale = 2f)
@Composable
private fun OfflinePreview() =
    ProjectsTheme {
        HealthContent(HealthUiState.Error(R.string.health_error_offline, canRetry = true), onRetry = {})
    }
