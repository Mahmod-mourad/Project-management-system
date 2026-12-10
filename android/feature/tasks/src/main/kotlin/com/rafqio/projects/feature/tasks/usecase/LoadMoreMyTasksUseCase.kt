package com.rafqio.projects.feature.tasks.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.tasks.domain.TaskRepository
import javax.inject.Inject

internal class LoadMoreMyTasksUseCase
    @Inject
    constructor(
        private val tasks: TaskRepository,
        private val sessions: SessionRepository,
    ) {
        suspend operator fun invoke(): Result<Boolean, AppError> {
            val session = (sessions.state.value as? SessionState.SignedIn)?.session
            return if (session == null) Result.Failure(AppError.Unauthorized) else tasks.loadMore(session.userId)
        }
    }
