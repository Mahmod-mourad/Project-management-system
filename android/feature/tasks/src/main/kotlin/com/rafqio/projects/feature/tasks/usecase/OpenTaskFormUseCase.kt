package com.rafqio.projects.feature.tasks.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.core.common.andThen
import com.rafqio.projects.core.common.map
import com.rafqio.projects.feature.tasks.domain.TaskDraft
import com.rafqio.projects.feature.tasks.domain.TaskEditor
import com.rafqio.projects.feature.tasks.domain.TaskForm
import javax.inject.Inject

internal class OpenTaskFormUseCase
    @Inject
    constructor(
        private val editor: TaskEditor,
        private val sessions: SessionRepository,
    ) {
        /** No [taskId] is a new task, assigned to whoever is writing it. */
        suspend operator fun invoke(taskId: String?): Result<TaskForm, AppError> {
            val session = (sessions.state.value as? SessionState.SignedIn)?.session
            val draft =
                if (taskId == null) {
                    Result.Success(TaskDraft(assigneeId = session?.userId))
                } else {
                    editor.load(taskId)
                }
            return draft.andThen { task ->
                editor.projects().andThen { projects ->
                    editor.people().map { TaskForm(task, projects, it) }
                }
            }
        }
    }
