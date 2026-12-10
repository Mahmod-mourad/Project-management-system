package com.rafqio.projects.feature.auth.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.map
import com.rafqio.projects.core.network.apiCall
import com.rafqio.projects.feature.auth.domain.AuthRepository
import javax.inject.Inject

internal class AuthRepositoryImpl
    @Inject
    constructor(
        private val api: AuthApi,
    ) : AuthRepository {
        override suspend fun logIn(
            email: String,
            password: String,
        ): Result<Session, AppError> = apiCall { api.logIn(LogInRequest(email, password)) }.map { it.toSession() }
    }

internal fun AuthResponse.toSession() =
    Session(token = accessToken, userId = user.id, tenantId = user.tenantId, role = user.role)
