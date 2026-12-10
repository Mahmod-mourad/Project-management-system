package com.rafqio.projects.feature.dashboard

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.rafqio.projects.feature.dashboard.ui.DashboardScreen
import kotlinx.serialization.Serializable

fun NavGraphBuilder.dashboardScreen() {
    composable<DashboardRoute> { DashboardScreen() }
}

@Serializable
data object DashboardRoute
