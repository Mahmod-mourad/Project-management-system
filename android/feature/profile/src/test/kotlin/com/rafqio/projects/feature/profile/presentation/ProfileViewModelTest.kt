package com.rafqio.projects.feature.profile.presentation

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.profile.FakeProfileRepository
import com.rafqio.projects.feature.profile.NOUR
import com.rafqio.projects.feature.profile.R
import com.rafqio.projects.feature.profile.signedIn
import com.rafqio.projects.feature.profile.usecase.LoadProfileUseCase
import com.rafqio.projects.feature.profile.usecase.SignOutUseCase
import com.rafqio.projects.feature.profile.usecase.UpdateProfileUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
class ProfileViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val profiles = FakeProfileRepository()
    private val sessions = signedIn()
    private val viewModel by lazy {
        ProfileViewModel(
            LoadProfileUseCase(profiles, sessions),
            UpdateProfileUseCase(profiles, sessions),
            SignOutUseCase(profiles, sessions),
        )
    }

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private fun ready() = viewModel.state.value.content as ProfileContent.Ready

    @Test
    fun `shows loading, then the profile and its organisation`() =
        runTest(dispatcher) {
            assertEquals(ProfileContent.Loading, viewModel.state.value.content)
            advanceUntilIdle()

            assertEquals("Nour Adel", ready().fullName)
            assertEquals("Acme", ready().organisation?.name)
            assertEquals(listOf("profile", "organisation tenant-uuid"), profiles.calls)
        }

    @Test
    fun `offline says so, and retry loads it`() =
        runTest(dispatcher) {
            profiles.profileAnswer = Result.Failure(AppError.Offline)
            viewModel
            advanceUntilIdle()
            assertEquals(ProfileContent.Failed(R.string.profile_error_offline), viewModel.state.value.content)

            profiles.profileAnswer = Result.Success(NOUR)
            viewModel.onEvent(ProfileEvent.Retry)
            advanceUntilIdle()

            assertEquals("Nour Adel", ready().fullName)
        }

    @Test
    fun `an organisation that can't be loaded doesn't hide the profile`() =
        runTest(dispatcher) {
            profiles.organisationAnswer = Result.Failure(AppError.ExternalFailure)
            viewModel
            advanceUntilIdle()

            assertEquals(null, ready().organisation)
            assertEquals("Nour Adel", ready().fullName)
        }

    @Test
    fun `saving sends the trimmed values for the signed-in user`() =
        runTest(dispatcher) {
            viewModel
            advanceUntilIdle()
            viewModel.onEvent(ProfileEvent.NameChanged("  Nour A.  "))

            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            assertEquals("update user-uuid Nour A.", profiles.calls.last())
            assertEquals("Nour A.", ready().fullName)
            assertEquals(FormStatus.Done(R.string.profile_saved), ready().status)
        }

    @Test
    fun `an empty name is not sent`() =
        runTest(dispatcher) {
            viewModel
            advanceUntilIdle()
            viewModel.onEvent(ProfileEvent.NameChanged("   "))

            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            assertEquals(true, ready().nameMissing)
            assertFalse(profiles.calls.any { it.startsWith("update") })
        }

    @Test
    fun `a double tap saves once`() =
        runTest(dispatcher) {
            profiles.takesMillis = 1_000
            viewModel
            advanceUntilIdle()

            viewModel.onEvent(ProfileEvent.Save)
            runCurrent()
            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            assertEquals(1, profiles.calls.count { it.startsWith("update") })
        }

    @Test
    fun `a failed save keeps what was typed`() =
        runTest(dispatcher) {
            viewModel
            advanceUntilIdle()
            viewModel.onEvent(ProfileEvent.PhoneChanged("0111"))
            profiles.failWith = AppError.Offline

            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            assertEquals("0111", ready().phone)
            assertEquals(FormStatus.Failed(R.string.profile_error_offline), ready().status)
        }

    @Test
    fun `signing out ends the session`() =
        runTest(dispatcher) {
            viewModel
            advanceUntilIdle()

            viewModel.onEvent(ProfileEvent.SignOut)
            advanceUntilIdle()

            assertEquals(SessionState.SignedOut, sessions.state.value)
        }

    @Test
    fun `the screen state never prints personal data`() =
        runTest(dispatcher) {
            viewModel
            advanceUntilIdle()

            assertFalse("nour@example.com" in viewModel.state.value.toString())
        }
}
