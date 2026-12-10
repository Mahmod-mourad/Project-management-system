package com.rafqio.projects.feature.profile.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.profile.FakeProfileRepository
import com.rafqio.projects.feature.profile.signedIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SignOutUseCaseTest {
    private val profiles = FakeProfileRepository()
    private val sessions = signedIn()
    private val signOut = SignOutUseCase(profiles, sessions)

    @Test
    fun `tells the server, then forgets the session`() =
        runTest {
            signOut()

            assertEquals(listOf("logout"), profiles.calls)
            assertEquals(SessionState.SignedOut, sessions.state.value)
        }

    @Test
    fun `works offline`() =
        runTest {
            profiles.failWith = AppError.Offline

            signOut()

            assertEquals(SessionState.SignedOut, sessions.state.value)
        }

    @Test
    fun `doesn't wait long for a sleeping server`() =
        runTest {
            profiles.takesMillis = LOG_OUT_WAIT_MILLIS * 20

            signOut()

            assertEquals(LOG_OUT_WAIT_MILLIS, currentTime)
            assertEquals(SessionState.SignedOut, sessions.state.value)
        }

    @Test
    fun `leaving the screen halfway still signs out`() =
        runTest {
            profiles.takesMillis = 1_000
            val job = launch { signOut() }
            runCurrent()

            job.cancel()
            advanceUntilIdle()

            assertEquals(SessionState.SignedOut, sessions.state.value)
        }
}
