package com.rafqio.projects.feature.health.domain

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result

internal interface HealthRepository {
    suspend fun check(): Result<ServerStatus, AppError>
}
