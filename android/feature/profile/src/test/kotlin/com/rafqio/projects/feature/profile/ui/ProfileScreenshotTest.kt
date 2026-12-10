package com.rafqio.projects.feature.profile.ui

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
import com.rafqio.projects.feature.profile.ACME
import com.rafqio.projects.feature.profile.R
import com.rafqio.projects.feature.profile.domain.PasswordProblem
import com.rafqio.projects.feature.profile.presentation.ChangePasswordUiState
import com.rafqio.projects.feature.profile.presentation.DeleteAccountUiState
import com.rafqio.projects.feature.profile.presentation.ProfileContent
import com.rafqio.projects.feature.profile.presentation.ProfileUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Each state that changes what's on screen, light and dark, plus 200% text.
 * The clock is paused and moved a fixed step, and each shot asserts a message
 * is on screen first, so a blank render can't pass.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class ProfileScreenshotTest(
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
        compose.onRoot().captureRoboImage("src/test/screenshots/profile_${shot.name}.png")
    }

    companion object {
        private const val CLOCK_STEP_MILLIS = 500L

        private val ready =
            ProfileContent.Ready("nour@example.com", "manager", ACME, "Nour Adel", "0100 000 0000", "Design")
        private val offline = ProfileContent.Failed(R.string.profile_error_offline)
        private val mismatch =
            ChangePasswordUiState(
                newProblem = PasswordProblem.TooShort,
                repeatedProblem = PasswordProblem.DoesNotMatch,
            )
        private val refused = DeleteAccountUiState(status = FormStatus.Failed(R.string.profile_error_still_needed))

        @Composable
        private fun Profile(content: ProfileContent) =
            ProfileScreenContent(ProfileUiState(content), onEvent = {}, onChangePassword = {}, onDeleteAccount = {})

        @Composable
        private fun Password(state: ChangePasswordUiState) = ChangePasswordContent(state, onEvent = {}, onBack = {})

        @Composable
        private fun Delete(state: DeleteAccountUiState) =
            DeleteAccountContent(state, onPasswordChanged = {}, onSubmit = {}, onBack = {})

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shots(): List<Array<Any>> =
            listOf(
                Shot("ready_light", R.string.profile_email_label) { Profile(ready) },
                Shot("ready_dark", R.string.profile_email_label, dark = true) { Profile(ready) },
                Shot("ready_font200", R.string.profile_email_label, fontScale = 2f) { Profile(ready) },
                Shot("offline_light", R.string.profile_error_offline) { Profile(offline) },
                Shot("offline_dark", R.string.profile_error_offline, dark = true) { Profile(offline) },
                Shot("password_problems_light", R.string.profile_problem_password_mismatch) { Password(mismatch) },
                Shot("delete_light", R.string.profile_delete_warning) { Delete(DeleteAccountUiState()) },
                Shot("delete_refused_dark", R.string.profile_error_still_needed, dark = true) { Delete(refused) },
            ).map { arrayOf(it) }
    }
}
