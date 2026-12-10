package com.rafqio.projects.feature.profile.ui

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.rafqio.projects.core.designsystem.ProjectsTheme
import com.rafqio.projects.feature.profile.FakeProfileRepository
import com.rafqio.projects.feature.profile.R
import com.rafqio.projects.feature.profile.presentation.ChangePasswordViewModel
import com.rafqio.projects.feature.profile.signedIn
import com.rafqio.projects.feature.profile.usecase.ChangePasswordUseCase
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The real screen and ViewModel together: what a state-only test can't see. */
@RunWith(RobolectricTestRunner::class)
internal class ChangePasswordBehaviorTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val viewModel = ChangePasswordViewModel(ChangePasswordUseCase(FakeProfileRepository(), signedIn()))

    private fun field(label: Int) = compose.onNodeWithText(context.getString(label))

    @Test
    fun `the confirmation stays after the fields empty themselves`() {
        compose.setContent { ProjectsTheme { ChangePasswordScreen(onBack = {}, viewModel = viewModel) } }

        field(R.string.profile_current_password_label).performTextInput("OldPassword1!")
        field(R.string.profile_new_password_label).performTextInput("NewPassword1!")
        field(R.string.profile_repeat_password_label).performTextInput("NewPassword1!")
        // The title says the same words as the button; the button is the clickable one.
        compose
            .onNode(
                hasText(context.getString(R.string.profile_change_password)) and hasClickAction(),
            ).performScrollTo()
            .performClick()
        compose.waitForIdle()

        compose
            .onNodeWithText(
                context.getString(R.string.profile_password_changed),
            ).performScrollTo()
            .assertIsDisplayed()
    }
}
