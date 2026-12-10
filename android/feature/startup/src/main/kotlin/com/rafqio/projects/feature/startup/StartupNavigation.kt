package com.rafqio.projects.feature.startup

import androidx.compose.runtime.Composable
import com.rafqio.projects.feature.startup.ui.StartupGateScreen

/** Wraps the whole app: shows [content], unless this version is too old to use. */
@Composable
fun StartupGate(
    versionCode: Long,
    content: @Composable () -> Unit,
) = StartupGateScreen(versionCode, content)
