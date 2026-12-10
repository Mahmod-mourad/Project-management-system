package com.rafqio.projects.feature.startup.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.core.testing.FakeSessions
import com.rafqio.projects.feature.startup.FakeStartupRepository
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StartupUseCasesTest {
    private val startup = FakeStartupRepository()
    private val sessions =
        FakeSessions(initial = SessionState.SignedIn(Session("jwt-1", "u", "t", "member")))
    private var now = REFRESH_AFTER_MILLIS
    private val refresh = RefreshSessionUseCase(startup, sessions) { now }
    private val isUpdateRequired = IsUpdateRequiredUseCase(startup)

    private fun token() = (sessions.state.value as? SessionState.SignedIn)?.session?.token

    @Test
    fun `a day-old token is swapped for a new one`() =
        runTest {
            refresh()

            assertEquals("jwt-2", token())
        }

    @Test
    fun `a younger token is left alone`() =
        runTest {
            now = REFRESH_AFTER_MILLIS - 1

            refresh()

            assertEquals(0, startup.refreshes)
            assertEquals("jwt-1", token())
        }

    @Test
    fun `a token that doesn't say its age is refreshed`() =
        runTest {
            startup.issuedAt = null

            refresh()

            assertEquals("jwt-2", token())
        }

    @Test
    fun `a refresh that fails keeps the old token`() =
        runTest {
            startup.token = Result.Failure(AppError.Offline)

            refresh()

            assertEquals("jwt-1", token())
        }

    @Test
    fun `nobody signed in means nothing to refresh`() =
        runTest {
            sessions.signOut()

            refresh()

            assertEquals(0, startup.refreshes)
        }

    @Test
    fun `an update is required only below the server's minimum`() =
        runTest {
            startup.minimum = Result.Success(5)

            assertEquals(true, isUpdateRequired(4))
            assertEquals(false, isUpdateRequired(5))
        }

    @Test
    fun `no answer from the server never locks anyone out`() =
        runTest {
            startup.minimum = Result.Failure(AppError.Offline)

            assertEquals(false, isUpdateRequired(1))
        }
}
