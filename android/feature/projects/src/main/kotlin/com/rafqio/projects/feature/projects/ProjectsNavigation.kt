package com.rafqio.projects.feature.projects

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.rafqio.projects.feature.projects.ui.ProjectDetailScreen
import com.rafqio.projects.feature.projects.ui.ProjectsScreen
import kotlinx.serialization.Serializable

/** The list, and the project reached from it. */
fun NavGraphBuilder.projectsScreens(
    navController: NavController,
    onOpenTask: (String) -> Unit,
) {
    composable<ProjectsRoute> { entry ->
        ProjectsScreen(
            // A second tap while the first is still opening is ignored.
            onOpen = {
                if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    navController.navigate(ProjectDetailRoute(it)) { launchSingleTop = true }
                }
            },
        )
    }
    composable<ProjectDetailRoute> { entry ->
        ProjectDetailScreen(
            onBack = dropUnlessResumed { navController.popBackStack() },
            onOpenTask = {
                if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) onOpenTask(it)
            },
        )
    }
}

@Serializable
data object ProjectsRoute

@Serializable
internal data class ProjectDetailRoute(
    val projectId: String,
)
