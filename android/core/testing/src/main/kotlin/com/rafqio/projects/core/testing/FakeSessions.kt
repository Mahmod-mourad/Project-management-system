package com.rafqio.projects.core.testing

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import kotlinx.coroutines.flow.MutableStateFlow

/** The session held in memory, as the real repository behaves toward its callers. */
class FakeSessions(
    var keeps: Boolean = true,
    initial: SessionState = SessionState.SignedOut,
) : SessionRepository {
    override val state = MutableStateFlow(initial)

    override suspend fun signIn(session: Session): Result<Unit, AppError> {
        if (!keeps) return Result.Failure(AppError.Unexpected)
        state.value = SessionState.SignedIn(session)
        return Result.Success(Unit)
    }

    override suspend fun signOut() {
        state.value = SessionState.SignedOut
    }

    override suspend fun renew(
        oldToken: String,
        newToken: String,
    ) {
        val session = (state.value as? SessionState.SignedIn)?.session
        if (session?.token == oldToken) state.value = SessionState.SignedIn(session.copy(token = newToken))
    }

    override suspend fun rotate(
        userId: String,
        newToken: String,
    ) {
        val session = (state.value as? SessionState.SignedIn)?.session
        if (session?.userId == userId) state.value = SessionState.SignedIn(session.copy(token = newToken))
    }

    override fun expire(token: String) = Unit
}
