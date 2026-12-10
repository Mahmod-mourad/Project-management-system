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
        ): Result<Unit, AppError> =
            if (startedFrom == null) {
                editor.create(taskId, draft.tidied())
            } else {
                // Both sides, so spaces already on the server are not taken for an edit.
                editor.update(taskId, startedFrom.tidied(), draft.tidied())
            }

        private fun TaskDraft.tidied() = copy(title = title.trim(), description = description.trim())
    }
