package com.rafqio.projects.feature.tasks

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.tasks.domain.Named
import com.rafqio.projects.feature.tasks.domain.TaskDraft
import com.rafqio.projects.feature.tasks.domain.TaskEditor
import kotlinx.coroutines.delay

internal class FakeTaskEditor : TaskEditor {
    var task = TaskDraft(title = "Ship")
    var loadFailure: AppError? = null
    var saveFailure: AppError? = null
    val created = mutableListOf<Pair<String, TaskDraft>>()
    val updated = mutableListOf<Pair<String, TaskDraft>>()

    override suspend fun load(taskId: String) = answer(loadFailure, task)

    override suspend fun projects() = answer(loadFailure, listOf(Named("p", "Web")))

    override suspend fun people() = answer(loadFailure, listOf(Named("me", "Me")))

    override suspend fun create(
        taskId: String,
        draft: TaskDraft,
    ): Result<Unit, AppError> {
        delay(1)
        created += taskId to draft
        return answer(saveFailure, Unit)
    }

    override suspend fun update(
        taskId: String,
        startedFrom: TaskDraft,
        draft: TaskDraft,
    ): Result<Unit, AppError> {
        updated += taskId to draft
        return answer(saveFailure, Unit)
    }

    private fun <T> answer(
        failure: AppError?,
        value: T,
    ): Result<T, AppError> = failure?.let { Result.Failure(it) } ?: Result.Success(value)
}
