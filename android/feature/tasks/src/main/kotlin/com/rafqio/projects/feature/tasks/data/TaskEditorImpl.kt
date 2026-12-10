package com.rafqio.projects.feature.tasks.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.map
import com.rafqio.projects.core.network.apiCall
import com.rafqio.projects.feature.tasks.domain.Named
import com.rafqio.projects.feature.tasks.domain.TaskDraft
import com.rafqio.projects.feature.tasks.domain.TaskEditor
import javax.inject.Inject

/** The server's largest page. An organisation with more projects picks from the newest. */
private const val PROJECT_CHOICES = 100

internal class TaskEditorImpl
    @Inject
    constructor(
        private val api: TaskEditorApi,
    ) : TaskEditor {
        override suspend fun load(taskId: String): Result<TaskDraft, AppError> =
            apiCall { api.task(taskId) }.map { it.toDraft() }

        override suspend fun projects(): Result<List<Named>, AppError> =
            apiCall { api.projects(PROJECT_CHOICES) }.map { rows -> rows.map { Named(it.id, it.name) } }

        override suspend fun people(): Result<List<Named>, AppError> =
            apiCall { api.people() }.map { rows ->
                rows.map { Named(it.id, it.fullName ?: it.email.orEmpty()) }.sortedBy { it.name.lowercase() }
            }

        override suspend fun create(
            taskId: String,
            draft: TaskDraft,
        ): Result<Unit, AppError> = apiCall { api.create(draft.toBody(taskId)) }.map { }

        override suspend fun update(
            taskId: String,
            startedFrom: TaskDraft,
            draft: TaskDraft,
        ): Result<Unit, AppError> = apiCall { api.update(taskId, changes(startedFrom, draft)) }.map { }
    }
