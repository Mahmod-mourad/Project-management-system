package com.rafqio.projects.feature.startup.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.feature.startup.presentation.StartupUiState
import com.rafqio.projects.feature.startup.presentation.StartupViewModel

@Composable
internal fun StartupGateScreen(
    versionCode: Long,
    content: @Composable () -> Unit,
    viewModel: StartupViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(versionCode) { viewModel.start(versionCode) }
    when (state) {
        StartupUiState.Continue -> content()
        StartupUiState.UpdateRequired -> {
            val links = LocalUriHandler.current
            val appId = LocalContext.current.packageName
            UpdateRequiredContent(onUpdate = { links.openStorePage(appId) })
        }
    }
}
