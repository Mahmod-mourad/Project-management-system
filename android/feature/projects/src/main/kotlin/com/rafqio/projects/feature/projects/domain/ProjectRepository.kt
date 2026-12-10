package com.rafqio.projects.feature.projects.domain

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import kotlinx.coroutines.flow.Flow

internal const val PROJECTS_PAGE_SIZE = 30

internal interface ProjectRepository {
    fun saved(userId: String): Flow<ProjectList?>

    /** Replaces the saved list with the first page. */
    suspend fun refresh(userId: String): Result<Unit, AppError>

    /** Adds the next page to the saved list. */
    suspend fun loadMore(userId: String): Result<Unit, AppError>

    /** Asks the server. Results are not saved. */
    suspend fun search(text: String): Result<List<ProjectSummary>, AppError>

    fun savedDetail(
        userId: String,
        projectId: String,
    ): Flow<ProjectDetail?>

    suspend fun refreshDetail(
        userId: String,
        projectId: String,
    ): Result<Unit, AppError>
}
