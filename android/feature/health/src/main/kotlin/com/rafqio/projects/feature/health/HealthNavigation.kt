package com.rafqio.projects.feature.health

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.rafqio.projects.feature.health.ui.HealthScreen
import kotlinx.serialization.Serializable

/** The server status screen, the home screen until the task list exists. */
fun NavGraphBuilder.healthScreen() {
    composable<HealthRoute> { HealthScreen() }
}

@Serializable
data object HealthRoute
