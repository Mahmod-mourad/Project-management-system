package com.rafqio.projects.feature.auth.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.feature.auth.domain.AuthRepository
import kotlinx.coroutines.delay

internal class FakeAuthRepository(
    var answer: Result<Session, AppError> = Result.Success(Session("jwt-1", "user-uuid", "tenant-uuid", "member")),
) : AuthRepository {
    /** How long each call takes, on the test's clock. */
    var takesMillis = 0L
    val logIns = mutableListOf<Pair<String, String>>()

    override suspend fun logIn(
        email: String,
        password: String,
    ): Result<Session, AppError> {
        logIns += email to password
        delay(takesMillis)
        return answer
    }
}
