package com.rafqio.projects

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.rafqio.projects.feature.health.HealthRoute
import com.rafqio.projects.feature.health.healthScreen

/** The app's navigation. Phase 2 puts the sign-in graph in front of it. */
@Composable
internal fun AppRoot() {
    NavHost(navController = rememberNavController(), startDestination = HealthRoute) {
        healthScreen()
    }
}
