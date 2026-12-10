package com.rafqio.projects.feature.tasks.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.tasks.domain.Task
import com.rafqio.projects.feature.tasks.domain.TaskRepository
import javax.inject.Inject

/** The server refuses a longer search. */
private const val MAX_SEARCH_LENGTH = 100

internal class SearchMyTasksUseCase
    @Inject
    constructor(
        private val tasks: TaskRepository,
        private val sessions: SessionRepository,
    ) {
        suspend operator fun invoke(text: String): Result<List<Task>, AppError> {
            val session = (sessions.state.value as? SessionState.SignedIn)?.session
            return if (session == null) {
                Result.Failure(AppError.Unauthorized)
            } else {
                tasks.search(session.userId, text.trim().take(MAX_SEARCH_LENGTH))
            }
        }
    }
