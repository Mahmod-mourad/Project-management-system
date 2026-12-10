package com.rafqio.projects.feature.health.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.map
import com.rafqio.projects.core.network.apiCall
import com.rafqio.projects.feature.health.domain.HealthRepository
import com.rafqio.projects.feature.health.domain.ServerStatus
import javax.inject.Inject

internal class HealthRepositoryImpl
    @Inject
    constructor(
        private val api: HealthApi,
    ) : HealthRepository {
        override suspend fun check(): Result<ServerStatus, AppError> =
            apiCall { api.check() }.map { if (it.status == "ok") ServerStatus.Up else ServerStatus.Degraded }
    }
