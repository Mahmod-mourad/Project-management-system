package com.rafqio.projects.feature.profile.presentation

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.profile.FakeProfileRepository
import com.rafqio.projects.feature.profile.R
import com.rafqio.projects.feature.profile.domain.PasswordProblem
import com.rafqio.projects.feature.profile.signedIn
import com.rafqio.projects.feature.profile.usecase.ChangePasswordUseCase
import com.rafqio.projects.feature.profile.usecase.DeleteAccountUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PasswordViewModelsTest {
    private val dispatcher = StandardTestDispatcher()
    private val profiles = FakeProfileRepository()
    private val sessions = signedIn()
    private val change by lazy { ChangePasswordViewModel(ChangePasswordUseCase(profiles, signedIn())) }
    private val delete by lazy { DeleteAccountViewModel(DeleteAccountUseCase(profiles, sessions)) }

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private fun type(
        new: String = "NewPassword1!",
        repeated: String = new,
    ) {
        change.onEvent(ChangePasswordEvent.CurrentChanged("OldPassword1!"))
        change.onEvent(ChangePasswordEvent.NewChanged(new))
        change.onEvent(ChangePasswordEvent.RepeatedChanged(repeated))
    }

    @Test
    fun `short or different new passwords are not sent`() =
        runTest(dispatcher) {
            type(new = "short", repeated = "other")

            change.onEvent(ChangePasswordEvent.Submit)
            advanceUntilIdle()

            assertEquals(PasswordProblem.TooShort, change.state.value.newProblem)
            assertEquals(PasswordProblem.DoesNotMatch, change.state.value.repeatedProblem)
            assertEquals(emptyList<String>(), profiles.calls)
        }

    @Test
    fun `a changed password empties the form`() =
        runTest(dispatcher) {
            type()

            change.onEvent(ChangePasswordEvent.Submit)
            advanceUntilIdle()

            assertEquals("", change.state.value.current)
            assertEquals("", change.state.value.new)
            assertEquals(FormStatus.Done(R.string.profile_password_changed), change.state.value.status)
        }

    @Test
    fun `a wrong current password says so and stays signed in`() =
        runTest(dispatcher) {
            profiles.failWith = AppError.Validation(emptyMap())
            type()

            change.onEvent(ChangePasswordEvent.Submit)
            advanceUntilIdle()

            assertEquals(FormStatus.Failed(R.string.profile_error_password_refused), change.state.value.status)
            assertFalse(sessions.state.value == SessionState.SignedOut)
        }

    @Test
    fun `deleting the account signs out`() =
        runTest(dispatcher) {
            delete.onPasswordChanged("Password123!")

            delete.onSubmit()
            advanceUntilIdle()

            assertEquals(listOf("delete-account"), profiles.calls)
            assertEquals(SessionState.SignedOut, sessions.state.value)
        }

    @Test
    fun `the last administrator is told why, and stays signed in`() =
        runTest(dispatcher) {
            profiles.failWith = AppError.Conflict(reason = null)
            delete.onPasswordChanged("Password123!")

            delete.onSubmit()
            advanceUntilIdle()

            assertEquals(FormStatus.Failed(R.string.profile_error_still_needed), delete.state.value.status)
            assertFalse(sessions.state.value == SessionState.SignedOut)
        }

    @Test
    fun `deleting without a password sends nothing`() =
        runTest(dispatcher) {
            delete.onSubmit()
            advanceUntilIdle()

            assertEquals(PasswordProblem.Required, delete.state.value.problem)
            assertEquals(emptyList<String>(), profiles.calls)
        }

    @Test
    fun `neither screen state prints a password`() {
        assertFalse("Secret123!" in ChangePasswordUiState(current = "Secret123!").toString())
        assertFalse("Secret123!" in DeleteAccountUiState(password = "Secret123!").toString())
    }
}
