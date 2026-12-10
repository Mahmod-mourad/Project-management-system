package com.rafqio.projects.feature.dashboard.domain

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import kotlinx.coroutines.flow.Flow

internal interface DashboardRepository {
    fun saved(userId: String): Flow<Summary?>

    suspend fun refresh(userId: String): Result<Unit, AppError>
}
