package com.rafqio.projects.feature.profile

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.rafqio.projects.feature.profile.ui.ChangePasswordScreen
import com.rafqio.projects.feature.profile.ui.DeleteAccountScreen
import com.rafqio.projects.feature.profile.ui.ProfileScreen
import kotlinx.serialization.Serializable

/** The profile, and the two screens reached from it. */
fun NavGraphBuilder.profileScreens(navController: NavController) {
    composable<ProfileRoute> {
        ProfileScreen(
            onChangePassword = { navController.navigate(ChangePasswordRoute) { launchSingleTop = true } },
            onDeleteAccount = { navController.navigate(DeleteAccountRoute) { launchSingleTop = true } },
        )
    }
    composable<ChangePasswordRoute> { ChangePasswordScreen(onBack = { navController.popBackStack() }) }
    composable<DeleteAccountRoute> { DeleteAccountScreen(onBack = { navController.popBackStack() }) }
}

@Serializable
data object ProfileRoute

@Serializable
internal data object ChangePasswordRoute

@Serializable
internal data object DeleteAccountRoute
