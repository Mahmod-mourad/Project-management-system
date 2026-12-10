package com.rafqio.projects.feature.tasks.domain

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result

/** Reading and writing one task. Needs the server: nothing here works offline. */
internal interface TaskEditor {
    suspend fun load(taskId: String): Result<TaskDraft, AppError>

    suspend fun projects(): Result<List<Named>, AppError>

    suspend fun people(): Result<List<Named>, AppError>

    /** Safe to repeat: the same [taskId] never makes a second task. */
    suspend fun create(
        taskId: String,
        draft: TaskDraft,
    ): Result<Unit, AppError>

    /** Sends only what differs, so a change someone else made meanwhile is not undone. */
    suspend fun update(
        taskId: String,
        startedFrom: TaskDraft,
        draft: TaskDraft,
    ): Result<Unit, AppError>
}
