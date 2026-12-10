package com.rafqio.projects.feature.startup

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.startup.domain.StartupRepository

internal class FakeStartupRepository : StartupRepository {
    var minimum: Result<Long, AppError> = Result.Success(1)
    var token: Result<String, AppError> = Result.Success("jwt-2")
    var issuedAt: Long? = 0
    var refreshes = 0
    var versionChecks = 0

    override suspend fun minimumVersionCode() = minimum.also { versionChecks++ }

    override suspend fun newToken() = token.also { refreshes++ }

    override fun issuedAtMillis(token: String) = issuedAt
}
