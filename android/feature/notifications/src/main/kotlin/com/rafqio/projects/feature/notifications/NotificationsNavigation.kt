package com.rafqio.projects.feature.notifications

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.rafqio.projects.feature.notifications.ui.NotificationsScreen
import kotlinx.serialization.Serializable

/** The list. What a notification is about is shown by the feature that owns it. */
fun NavGraphBuilder.notificationsScreen(
    onOpenTask: (String) -> Unit,
    onOpenProject: (String) -> Unit,
) {
    composable<NotificationsRoute> { entry ->
        NotificationsScreen(
            // A second tap while the first screen is still opening is ignored.
            canOpen = { entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) },
            onOpenTask = onOpenTask,
            onOpenProject = onOpenProject,
        )
    }
}

@Serializable
data object NotificationsRoute
