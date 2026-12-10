package com.rafqio.projects.feature.tasks

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.rafqio.projects.feature.tasks.ui.MyTasksScreen
import kotlinx.serialization.Serializable

fun NavGraphBuilder.tasksScreen() {
    composable<TasksRoute> { MyTasksScreen() }
}

/** The signed-in person's own tasks: where the app opens. */
@Serializable
data object TasksRoute
