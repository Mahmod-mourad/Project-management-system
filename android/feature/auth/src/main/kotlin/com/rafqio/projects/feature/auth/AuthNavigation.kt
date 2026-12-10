package com.rafqio.projects.feature.auth

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.rafqio.projects.feature.auth.ui.LogInScreen
import kotlinx.serialization.Serializable

/** A good sign-in changes the session, and the app's navigation follows it. */
fun NavGraphBuilder.logInScreen() {
    composable<LogInRoute> { LogInScreen() }
}

/** What a signed-out user sees. Accounts are created by an administrator, so there is no sign-up. */
@Serializable
data object LogInRoute
