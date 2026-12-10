package com.rafqio.projects.feature.tasks.domain

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import kotlinx.coroutines.flow.Flow

internal const val PAGE_SIZE = 30

internal interface TaskRepository {
    /** The saved copy, newest first. Empty until the first refresh succeeds. */
    fun saved(userId: String): Flow<List<Task>>

    /** Replaces the saved copy with the first page. True if there are more. */
    suspend fun refresh(userId: String): Result<Boolean, AppError>

    /** Adds the next page to the saved copy. True if there are more still. */
    suspend fun loadMore(userId: String): Result<Boolean, AppError>

    /** Asks the server. Results are not saved. */
    suspend fun search(
        userId: String,
        text: String,
    ): Result<List<Task>, AppError>
}
