package com.rafqio.projects.feature.auth.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.core.testing.FakeSessions
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SignInUseCaseTest {
    private val auth = FakeAuthRepository()
    private val sessions = FakeSessions()
    private val signIn = SignInUseCase(auth, sessions)

    @Test
    fun `a good login keeps the session`() =
        runTest {
            assertEquals(Result.Success(Unit), signIn("nour@example.com", "Password123!"))
            assertEquals(
                SessionState.SignedIn(Session("jwt-1", "user-uuid", "tenant-uuid", "member")),
                sessions.state.value,
            )
        }

    @Test
    fun `spaces around the email are dropped, the password is sent as typed`() =
        runTest {
            signIn("  nour@example.com ", " Password123! ")

            assertEquals(listOf("nour@example.com" to " Password123! "), auth.logIns)
        }

    @Test
    fun `a refused login keeps nothing`() =
        runTest {
            auth.answer = Result.Failure(AppError.Unauthorized)

            assertEquals(Result.Failure(AppError.Unauthorized), signIn("nour@example.com", "wrong-pass"))
            assertEquals(SessionState.SignedOut, sessions.state.value)
        }

    @Test
    fun `a login the phone can't keep is an error, not a silent success`() =
        runTest {
            sessions.keeps = false

            assertEquals(Result.Failure(AppError.Unexpected), signIn("nour@example.com", "Password123!"))
        }
}
