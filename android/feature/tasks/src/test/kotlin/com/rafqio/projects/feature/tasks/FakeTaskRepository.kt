package com.rafqio.projects.feature.tasks

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.core.testing.FakeSessions
import com.rafqio.projects.feature.tasks.domain.Task
import com.rafqio.projects.feature.tasks.domain.TaskPriority
import com.rafqio.projects.feature.tasks.domain.TaskRepository
import com.rafqio.projects.feature.tasks.domain.TaskStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

internal fun task(
    id: String,
    title: String = "Task $id",
) = Task(id, title, TaskStatus.InProgress, TaskPriority.High, "Website", LocalDate.of(2026, 12, 24))

internal fun signedIn() = FakeSessions(initial = SessionState.SignedIn(Session("jwt-1", "me", "tenant", "member")))

internal class FakeTaskRepository : TaskRepository {
    val cache = MutableStateFlow(emptyList<Task>())
    var onServer = listOf(task("1"))
    var failWith: AppError? = null
    var hasMore = false
    val searches = mutableListOf<String>()
    var loads = 0
    var takesMillis = 0L

    override fun saved(userId: String) = cache

    override suspend fun refresh(userId: String): Result<Boolean, AppError> {
        delay(takesMillis)
        failWith?.let { return Result.Failure(it) }
        cache.value = onServer
        return Result.Success(hasMore)
    }

    override suspend fun loadMore(userId: String): Result<Boolean, AppError> {
        loads++
        failWith?.let { return Result.Failure(it) }
        cache.value = cache.value + task("more")
        return Result.Success(false)
    }

    override suspend fun search(
        userId: String,
        text: String,
    ): Result<List<Task>, AppError> {
        searches += text
        failWith?.let { return Result.Failure(it) }
        return Result.Success(onServer.filter { text in it.title })
    }
}
