package com.rafqio.projects

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import com.rafqio.projects.feature.dashboard.DashboardRoute
import com.rafqio.projects.feature.notifications.NotificationsRoute
import com.rafqio.projects.feature.profile.ProfileRoute
import com.rafqio.projects.feature.projects.ProjectsRoute
import com.rafqio.projects.feature.tasks.TasksRoute

private class Tab(
    val route: Any,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
)

private val tabs =
    listOf(
        Tab(TasksRoute, R.string.tab_tasks, R.drawable.ic_tab_tasks),
        Tab(ProjectsRoute, R.string.tab_projects, R.drawable.ic_tab_projects),
        Tab(DashboardRoute, R.string.tab_dashboard, R.drawable.ic_tab_dashboard),
        Tab(NotificationsRoute, R.string.tab_notifications, R.drawable.ic_tab_notifications),
        Tab(ProfileRoute, R.string.tab_profile, R.drawable.ic_tab_profile),
    )

/** Shown only on a tab's own screen; the screens reached from a tab have their Back button. */
internal fun NavDestination?.isTab() = this != null && tabs.any { hasRoute(it.route::class) }

/** Five labels share the width; past this size they break in the middle of a word. */
private const val TAB_MAX_FONT_SCALE = 1.3f

@Composable
internal fun MainTabs(
    current: NavDestination?,
    navController: NavHostController,
) {
    val density = LocalDensity.current
    val fontScale = minOf(density.fontScale, TAB_MAX_FONT_SCALE)
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
        Tabs(current, navController)
    }
}

@Composable
private fun Tabs(
    current: NavDestination?,
    navController: NavHostController,
) = NavigationBar {
    tabs.forEach { tab ->
        NavigationBarItem(
            selected = current?.hasRoute(tab.route::class) == true,
            onClick = { navController.openTab(tab.route) },
            // The label under it says the same thing, so the icon is silent.
            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
            label = { Text(stringResource(tab.label)) },
        )
    }
}

/** Drops what switching tabs saved aside, with the ViewModels that held it. */
internal fun NavHostController.clearSavedTabs() {
    clearBackStack<TasksRoute>()
    clearBackStack<ProjectsRoute>()
    clearBackStack<DashboardRoute>()
    clearBackStack<NotificationsRoute>()
    clearBackStack<ProfileRoute>()
}

private fun NavHostController.openTab(route: Any) =
    navigate(route) {
        // Not the graph's start destination: that is login when the app was
        // opened signed out, and popping to it would let tabs pile up.
        popUpTo<TasksRoute> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
