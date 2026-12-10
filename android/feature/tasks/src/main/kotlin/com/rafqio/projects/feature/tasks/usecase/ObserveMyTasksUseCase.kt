package com.rafqio.projects.feature.tasks.usecase

import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.tasks.domain.Task
import com.rafqio.projects.feature.tasks.domain.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import javax.inject.Inject

internal class ObserveMyTasksUseCase
    @Inject
    constructor(
        private val tasks: TaskRepository,
        private val sessions: SessionRepository,
    ) {
        operator fun invoke(): Flow<List<Task>> {
            val session = (sessions.state.value as? SessionState.SignedIn)?.session
            return if (session == null) emptyFlow() else tasks.saved(session.userId)
        }
    }
