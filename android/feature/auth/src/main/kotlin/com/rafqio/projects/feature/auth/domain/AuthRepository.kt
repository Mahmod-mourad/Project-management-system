package com.rafqio.projects.feature.auth.domain

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session

internal interface AuthRepository {
    /**
     * A wrong email or password is [AppError.Unauthorized], and an organisation
     * that is not active is [AppError.Forbidden]. Here Unauthorized means "those
     * details don't match", not "your session ended".
     */
    suspend fun logIn(
        email: String,
        password: String,
    ): Result<Session, AppError>
}
