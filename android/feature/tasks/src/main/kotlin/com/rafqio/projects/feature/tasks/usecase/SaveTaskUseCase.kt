package com.rafqio.projects.feature.tasks.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.tasks.domain.TaskDraft
import com.rafqio.projects.feature.tasks.domain.TaskEditor
import javax.inject.Inject

internal class SaveTaskUseCase
    @Inject
    constructor(
        private val editor: TaskEditor,
    ) {
        /** No [startedFrom] is a new task. */
        suspend operator fun invoke(
            taskId: String,
            draft: TaskDraft,
            startedFrom: TaskDraft?,
        ): Result<Unit, AppError> {
            val tidy = draft.copy(title = draft.title.trim(), description = draft.description.trim())
            return if (startedFrom == null) {
                editor.create(taskId, tidy)
            } else {
                editor.update(taskId, startedFrom, tidy)
            }
        }
    }
