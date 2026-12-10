package com.rafqio.projects.feature.auth.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.core.designsystem.ProjectsTheme
import com.rafqio.projects.feature.auth.R
import com.rafqio.projects.feature.auth.domain.FieldProblem
import com.rafqio.projects.feature.auth.presentation.LogInUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.rafqio.projects.core.designsystem.R as DesignR

/**
 * The sign-in form in each state that changes what's on screen,
 * light and dark, plus 200% text, as references in src/test/screenshots.
 * The clock is paused and moved a fixed
 * step (the busy spinner never stops), and each shot asserts a message is on
 * screen first, so a blank render can't pass.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class AuthScreenshotTest(
    private val shot: Shot,
) {
    class Shot(
        val name: String,
        @param:StringRes val message: Int,
        val dark: Boolean = false,
        val fontScale: Float = 1f,
        val content: @Composable () -> Unit,
    ) {
        override fun toString() = name
    }

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun screenshot() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, shot.fontScale)) {
                ProjectsTheme(darkTheme = shot.dark) { shot.content() }
            }
        }
        compose.mainClock.advanceTimeBy(CLOCK_STEP_MILLIS)
        val context = ApplicationProvider.getApplicationContext<Context>()
        compose.onNodeWithText(context.getString(shot.message)).assertIsDisplayed()
        compose.onRoot().captureRoboImage("src/test/screenshots/auth_${shot.name}.png")
    }

    companion object {
        private const val CLOCK_STEP_MILLIS = 500L

        private val logInProblems =
            LogInUiState(
                emailProblem = FieldProblem.Required,
                passwordProblem = FieldProblem.Required,
            )
        private val logInFailed =
            LogInUiState(email = "nour@example.com", status = FormStatus.Failed(R.string.auth_error_wrong_details))
        private val inactive =
            LogInUiState(
                email = "nour@example.com",
                status = FormStatus.Failed(R.string.auth_error_organisation_inactive),
            )

        @Composable
        private fun LogIn(state: LogInUiState) = LogInContent(state, onEvent = {})

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shots(): List<Array<Any>> =
            listOf(
                Shot("login_editing_light", R.string.auth_no_account) {
                    LogIn(LogInUiState(email = "nour@example.com"))
                },
                Shot("login_editing_dark", R.string.auth_no_account, dark = true) {
                    LogIn(LogInUiState(email = "nour@example.com"))
                },
                Shot("login_problems_light", R.string.auth_problem_email_required) { LogIn(logInProblems) },
                Shot("login_problems_dark", R.string.auth_problem_email_required, dark = true) { LogIn(logInProblems) },
                Shot("login_failed_light", R.string.auth_error_wrong_details) { LogIn(logInFailed) },
                Shot("login_inactive_light", R.string.auth_error_organisation_inactive) { LogIn(inactive) },
                Shot(
                    "login_waking_light",
                    DesignR.string.design_waking,
                ) { LogIn(LogInUiState(status = FormStatus.Waking)) },
                Shot("login_problems_font200", R.string.auth_problem_email_required, fontScale = 2f) {
                    LogIn(logInProblems)
                },
            ).map { arrayOf(it) }
    }
}
