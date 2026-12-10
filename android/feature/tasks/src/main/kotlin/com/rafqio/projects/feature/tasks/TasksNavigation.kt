package com.rafqio.projects.feature.tasks

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.rafqio.projects.feature.tasks.ui.MyTasksScreen
import com.rafqio.projects.feature.tasks.ui.TaskFormScreen
import kotlinx.serialization.Serializable

/** My tasks, and the form that adds or changes one. */
fun NavGraphBuilder.tasksScreens(navController: NavController) {
    composable<TasksRoute> { entry ->
        // A second tap while the form is still opening is ignored.
        fun open(taskId: String?) {
            if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                navController.navigate(TaskFormRoute(taskId)) { launchSingleTop = true }
            }
        }
        MyTasksScreen(onNewTask = { open(null) }, onOpenTask = ::open)
    }
    composable<TaskFormRoute> {
        TaskFormScreen(
            onBack = dropUnlessResumed { navController.popBackStack() },
            // The save can finish while the app is in the background; this must still happen.
            onSaved = { navController.popBackStack<TaskFormRoute>(inclusive = true) },
        )
    }
}

/** For another feature that lists tasks. */
fun NavController.openTask(taskId: String) = navigate(TaskFormRoute(taskId)) { launchSingleTop = true }

/** The signed-in person's own tasks: where the app opens. */
@Serializable
data object TasksRoute

@Serializable
internal data class TaskFormRoute(
    val taskId: String? = null,
)
