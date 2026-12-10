package com.rafqio.projects.feature.profile.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.profile.FakeProfileRepository
import com.rafqio.projects.feature.profile.signedIn
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ChangePasswordUseCaseTest {
    private val profiles = FakeProfileRepository()
    private val sessions = signedIn()
    private val change = ChangePasswordUseCase(profiles, sessions)

    private fun token() = (sessions.state.value as SessionState.SignedIn).session.token

    @Test
    fun `carries on with the token the server handed back`() =
        runTest {
            profiles.newToken = "jwt-2"

            change("old-pass", "new-pass")

            assertEquals("jwt-2", token())
        }

    @Test
    fun `takes the new token even if a refresh replaced the old one meanwhile`() =
        runTest {
            profiles.newToken = "jwt-3"
            profiles.whileChangingPassword = { sessions.renew("jwt-1", "jwt-2") }

            change("old-pass", "new-pass")

            assertEquals("jwt-3", token())
        }

    @Test
    fun `keeps its token when the server sends none, as an older one does`() =
        runTest {
            change("old-pass", "new-pass")

            assertEquals("jwt-1", token())
        }

    @Test
    fun `keeps its token when the change fails`() =
        runTest {
            profiles.failWith = AppError.Offline
            profiles.newToken = "jwt-2"

            change("old-pass", "new-pass")

            assertEquals("jwt-1", token())
        }
}
