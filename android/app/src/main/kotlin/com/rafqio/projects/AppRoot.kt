package com.rafqio.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.auth.LogInRoute
import com.rafqio.projects.feature.auth.logInScreen
import com.rafqio.projects.feature.dashboard.dashboardScreen
import com.rafqio.projects.feature.notifications.notificationsScreen
import com.rafqio.projects.feature.profile.profileScreens
import com.rafqio.projects.feature.projects.openProject
import com.rafqio.projects.feature.projects.projectsScreens
import com.rafqio.projects.feature.tasks.TasksRoute
import com.rafqio.projects.feature.tasks.openTask
import com.rafqio.projects.feature.tasks.tasksScreens
import kotlinx.coroutines.flow.first

/**
 * Navigation follows the session. Signing in replaces the whole back stack
 * with home, and a sign-out or an expired token from anywhere replaces it
 * with login. Popping the screens, not just hiding them, clears their
 * ViewModels, so a typed email or password doesn't stay in memory.
 */
@Composable
internal fun AppRoot(viewModel: SessionViewModel = hiltViewModel()) {
    val session by viewModel.state.collectAsStateWithLifecycle()
    when (session) {
        // Still reading storage: show nothing, call nothing (no token is sent yet).
        SessionState.Loading -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        SessionState.SignedOut, is SessionState.SignedIn -> AppNavHost(signedIn = session is SessionState.SignedIn)
    }
}

@Composable
private fun AppNavHost(signedIn: Boolean) {
    val navController = rememberNavController()
    // Only the first start counts; after that the session effect below moves the user.
    val start: Any = remember { if (signedIn) TasksRoute else LogInRoute }
    val current = navController.currentBackStackEntryAsState().value?.destination
    Scaffold(
        bottomBar = { if (signedIn && current.isTab()) MainTabs(current, navController) },
        // Each screen has its own Scaffold, which handles the system bars.
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = start,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            logInScreen()
            tasksScreens(navController)
            projectsScreens(navController, onOpenTask = navController::openTask)
            dashboardScreen()
            notificationsScreen(onOpenTask = navController::openTask, onOpenProject = navController::openProject)
            profileScreens(navController, privacyUrl = BuildConfig.PRIVACY_URL)
        }
    }
    LaunchedEffect(signedIn) { navController.followSession(signedIn) }
}

private suspend fun NavHostController.followSession(signedIn: Boolean) {
    // Waits for the NavHost's first screen, so the check never runs on an empty stack.
    val here = currentBackStackEntryFlow.first().destination
    // Only crossing between signed out and signed in moves anyone: after a
    // rotation a signed-in user stays on whichever screen they were on.
    val onLogIn = here.hasRoute(LogInRoute::class)
    if (signedIn == onLogIn) {
        val target: Any = if (signedIn) TasksRoute else LogInRoute
        navigate(target) {
            popUpTo(graph.id) { inclusive = true }
            launchSingleTop = true
        }
        // A tab left behind is saved aside, not on the stack, so popping misses
        // it. Without this the next person gets the last one's screen back.
        clearSavedTabs()
    }
}
