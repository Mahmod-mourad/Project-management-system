package com.rafqio.projects.feature.tasks.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SignedOutCleanup
import com.rafqio.projects.core.common.map
import com.rafqio.projects.core.network.apiCall
import com.rafqio.projects.feature.tasks.domain.PAGE_SIZE
import com.rafqio.projects.feature.tasks.domain.Task
import com.rafqio.projects.feature.tasks.domain.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** One writer at a time, so a "load more" can't land in the middle of a refresh. */
@Singleton
internal class TaskRepositoryImpl
    @Inject
    constructor(
        private val api: TasksApi,
        private val cache: CachedTaskDao,
    ) : TaskRepository,
        SignedOutCleanup {
        private val writing = Mutex()

        // Waits for a refresh in flight, so it can't write after the delete.
        override suspend fun clear() = writing.withLock { cache.deleteAll() }

        override fun saved(userId: String): Flow<List<Task>> =
            cache.observe(userId).map { rows -> rows.map { it.toTask() } }

        override suspend fun refresh(userId: String): Result<Boolean, AppError> =
            writing.withLock {
                page(userId, offset = 0).map { rows ->
                    cache.replace(userId, rows.mapIndexed { index, task -> task.toCached(userId, index) })
                    rows.size == PAGE_SIZE
                }
            }

        override suspend fun loadMore(userId: String): Result<Boolean, AppError> =
            writing.withLock {
                val offset = cache.count(userId)
                page(userId, offset).map { rows ->
                    cache.insert(rows.mapIndexed { index, task -> task.toCached(userId, offset + index) })
                    rows.size == PAGE_SIZE
                }
            }

        override suspend fun search(
            userId: String,
            text: String,
        ): Result<List<Task>, AppError> =
            apiCall { api.tasks(userId, limit = PAGE_SIZE, offset = 0, text = text) }
                .map { rows -> rows.map { it.toTask() } }

        private suspend fun page(
            userId: String,
            offset: Int,
        ) = apiCall { api.tasks(userId, limit = PAGE_SIZE, offset = offset) }
    }
