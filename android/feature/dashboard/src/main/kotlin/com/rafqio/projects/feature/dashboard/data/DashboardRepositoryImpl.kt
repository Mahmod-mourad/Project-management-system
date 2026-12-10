package com.rafqio.projects.feature.dashboard.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.map
import com.rafqio.projects.core.database.SavedDocuments
import com.rafqio.projects.core.network.apiCall
import com.rafqio.projects.feature.dashboard.domain.DashboardRepository
import com.rafqio.projects.feature.dashboard.domain.Summary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import javax.inject.Inject

private const val NAME = "dashboard"

internal class DashboardRepositoryImpl
    @Inject
    constructor(
        private val api: DashboardApi,
        private val documents: SavedDocuments,
    ) : DashboardRepository {
        override fun saved(userId: String): Flow<Summary?> =
            documents.observe(userId, NAME).map { body -> body?.let(::decode) }

        override suspend fun refresh(userId: String): Result<Unit, AppError> =
            apiCall { api.summary() }.map { documents.save(userId, NAME, Json.encodeToString(it)) }

        // A copy saved by an older version of the app may not read; the next refresh replaces it.
        private fun decode(body: String): Summary? =
            try {
                Json.decodeFromString<SummaryDto>(body).toSummary()
            } catch (_: SerializationException) {
                null
            }
    }

private fun SummaryDto.toSummary() =
    Summary(
        myOpen = myTasks.open,
        myOverdue = myTasks.overdue,
        openTasks = tasks.open,
        overdueTasks = tasks.overdue,
        completedTasks = tasks.completed,
        totalTasks = tasks.total,
        projects = projects.total,
        projectsInProgress = projects.inProgress,
        projectsCompleted = projects.completed,
    )
