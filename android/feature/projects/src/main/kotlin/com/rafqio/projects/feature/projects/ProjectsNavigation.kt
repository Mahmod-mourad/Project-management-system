package com.rafqio.projects.feature.projects

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.rafqio.projects.feature.projects.ui.ProjectDetailScreen
import com.rafqio.projects.feature.projects.ui.ProjectFormScreen
import com.rafqio.projects.feature.projects.ui.ProjectsScreen
import kotlinx.serialization.Serializable

/** The list, the project reached from it, and the form that adds or changes one. */
fun NavGraphBuilder.projectsScreens(
    navController: NavController,
    onOpenTask: (String) -> Unit,
) {
    composable<ProjectsRoute> { entry ->
        ProjectsScreen(
            onOpen = { entry.ifResumed { navController.navigate(ProjectDetailRoute(it)) { launchSingleTop = true } } },
            onNew = { entry.ifResumed { navController.navigate(ProjectFormRoute()) { launchSingleTop = true } } },
        )
    }
    composable<ProjectDetailRoute> { entry ->
        val projectId = entry.arguments?.getString("projectId")
        ProjectDetailScreen(
            onBack = dropUnlessResumed { navController.popBackStack() },
            onOpenTask = { entry.ifResumed { onOpenTask(it) } },
            onEdit = {
                entry.ifResumed { navController.navigate(ProjectFormRoute(projectId)) { launchSingleTop = true } }
            },
        )
    }
    composable<ProjectFormRoute> {
        ProjectFormScreen(
            onBack = dropUnlessResumed { navController.popBackStack() },
            // The save can finish while the app is in the background; this must still happen.
            onSaved = { navController.popBackStack<ProjectFormRoute>(inclusive = true) },
        )
    }
}

/** One project, for a screen in another feature that names it. */
fun NavController.openProject(projectId: String) = navigate(ProjectDetailRoute(projectId)) { launchSingleTop = true }

/** A second tap while the first screen is still opening is ignored. */
private fun NavBackStackEntry.ifResumed(go: () -> Unit) {
    if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) go()
}

@Serializable
data object ProjectsRoute

@Serializable
internal data class ProjectDetailRoute(
    val projectId: String,
)

@Serializable
internal data class ProjectFormRoute(
    val projectId: String? = null,
)
