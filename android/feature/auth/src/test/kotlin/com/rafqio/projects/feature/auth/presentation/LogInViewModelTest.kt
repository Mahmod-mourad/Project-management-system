package com.rafqio.projects.feature.auth.presentation

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.WAKE_HINT_AFTER_MILLIS
import com.rafqio.projects.core.testing.FakeSessions
import com.rafqio.projects.feature.auth.R
import com.rafqio.projects.feature.auth.domain.FieldProblem
import com.rafqio.projects.feature.auth.usecase.FakeAuthRepository
import com.rafqio.projects.feature.auth.usecase.SignInUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LogInViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val auth = FakeAuthRepository()
    private val sessions = FakeSessions()
    private val viewModel by lazy { LogInViewModel(SignInUseCase(auth, sessions)) }

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private fun typeGoodDetails() {
        viewModel.onEvent(LogInEvent.EmailChanged(" nour@example.com "))
        viewModel.onEvent(LogInEvent.PasswordChanged("Password123!"))
    }

    @Test
    fun `submitting an empty form shows what's missing and sends nothing`() =
        runTest(dispatcher) {
            viewModel.onEvent(LogInEvent.Submit)
            advanceUntilIdle()

            assertEquals(FieldProblem.Required, viewModel.state.value.emailProblem)
            assertEquals(FieldProblem.Required, viewModel.state.value.passwordProblem)
            assertEquals(emptyList<Pair<String, String>>(), auth.logIns)
        }

    @Test
    fun `fixing a field clears its problem`() =
        runTest(dispatcher) {
            viewModel.onEvent(LogInEvent.Submit)

            viewModel.onEvent(LogInEvent.EmailChanged("n"))

            assertEquals(null, viewModel.state.value.emailProblem)
            assertEquals(FieldProblem.Required, viewModel.state.value.passwordProblem)
        }

    @Test
    fun `good details log in once, and the password is cleared after`() =
        runTest(dispatcher) {
            typeGoodDetails()

            viewModel.onEvent(LogInEvent.Submit)
            advanceUntilIdle()

            assertEquals(listOf("nour@example.com" to "Password123!"), auth.logIns)
            assertEquals("", viewModel.state.value.password)
            assertEquals(FormStatus.Editing, viewModel.state.value.status)
        }

    @Test
    fun `a double tap sends one request`() =
        runTest(dispatcher) {
            auth.takesMillis = 1_000
            typeGoodDetails()

            viewModel.onEvent(LogInEvent.Submit)
            runCurrent()
            viewModel.onEvent(LogInEvent.Submit)
            advanceUntilIdle()

            assertEquals(1, auth.logIns.size)
        }

    @Test
    fun `a wrong password says so in the login's own words, and keeps what was typed`() =
        runTest(dispatcher) {
            auth.answer = Result.Failure(AppError.Unauthorized)
            typeGoodDetails()

            viewModel.onEvent(LogInEvent.Submit)
            advanceUntilIdle()

            assertEquals(FormStatus.Failed(R.string.auth_error_wrong_details), viewModel.state.value.status)
            assertEquals("Password123!", viewModel.state.value.password)
        }

    @Test
    fun `offline says so and lets the person try again`() =
        runTest(dispatcher) {
            auth.answer = Result.Failure(AppError.Offline)
            typeGoodDetails()

            viewModel.onEvent(LogInEvent.Submit)
            advanceUntilIdle()

            assertEquals(FormStatus.Failed(R.string.auth_error_offline), viewModel.state.value.status)
        }

    @Test
    fun `a slow login says the server is waking`() =
        runTest(dispatcher) {
            auth.takesMillis = WAKE_HINT_AFTER_MILLIS * 2
            typeGoodDetails()

            viewModel.onEvent(LogInEvent.Submit)
            runCurrent()
            assertEquals(FormStatus.Submitting, viewModel.state.value.status)
            advanceTimeBy(WAKE_HINT_AFTER_MILLIS + 1)

            assertEquals(FormStatus.Waking, viewModel.state.value.status)
        }

    @Test
    fun `a fast login never shows the waking note`() =
        runTest(dispatcher) {
            auth.takesMillis = WAKE_HINT_AFTER_MILLIS / 2
            typeGoodDetails()
            val seen = mutableListOf<FormStatus>()
            backgroundScope.launch { viewModel.state.collect { seen += it.status } }

            viewModel.onEvent(LogInEvent.Submit)
            advanceUntilIdle()

            assertFalse(FormStatus.Waking in seen)
            assertEquals(FormStatus.Editing, viewModel.state.value.status)
        }

    @Test
    fun `a failed login can be tried again`() =
        runTest(dispatcher) {
            auth.answer = Result.Failure(AppError.Offline)
            typeGoodDetails()
            viewModel.onEvent(LogInEvent.Submit)
            advanceUntilIdle()

            auth.answer = Result.Success(Session("jwt-2", "user-uuid", "tenant-uuid", "member"))
            viewModel.onEvent(LogInEvent.Submit)
            advanceUntilIdle()

            assertEquals(2, auth.logIns.size)
            assertEquals(FormStatus.Editing, viewModel.state.value.status)
        }

    @Test
    fun `an edit clears an old server message`() =
        runTest(dispatcher) {
            auth.answer = Result.Failure(AppError.Unauthorized)
            typeGoodDetails()
            viewModel.onEvent(LogInEvent.Submit)
            advanceUntilIdle()

            viewModel.onEvent(LogInEvent.PasswordChanged("Password1234!"))

            assertEquals(FormStatus.Editing, viewModel.state.value.status)
        }

    @Test
    fun `a failed check clears an old server message and counts up, so focus can move again`() =
        runTest(dispatcher) {
            auth.answer = Result.Failure(AppError.Unauthorized)
            typeGoodDetails()
            viewModel.onEvent(LogInEvent.Submit)
            advanceUntilIdle()

            viewModel.onEvent(LogInEvent.PasswordChanged(""))
            viewModel.onEvent(LogInEvent.Submit)
            viewModel.onEvent(LogInEvent.Submit)

            assertEquals(FormStatus.Editing, viewModel.state.value.status)
            assertEquals(2, viewModel.state.value.failedChecks)
        }

    @Test
    fun `a login the phone can't keep says something went wrong`() =
        runTest(dispatcher) {
            sessions.keeps = false
            typeGoodDetails()

            viewModel.onEvent(LogInEvent.Submit)
            advanceUntilIdle()

            assertEquals(FormStatus.Failed(R.string.auth_error_unexpected), viewModel.state.value.status)
        }

    @Test
    fun `the screen state never prints the password`() {
        assertFalse("Password123!" in LogInUiState(email = "nour@example.com", password = "Password123!").toString())
    }
}
