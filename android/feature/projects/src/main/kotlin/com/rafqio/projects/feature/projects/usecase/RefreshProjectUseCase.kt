package com.rafqio.projects.feature.projects.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.projects.domain.ProjectRepository
import javax.inject.Inject

internal class RefreshProjectUseCase
    @Inject
    constructor(
        private val projects: ProjectRepository,
        private val sessions: SessionRepository,
    ) {
        suspend operator fun invoke(projectId: String): Result<Unit, AppError> {
            val session = (sessions.state.value as? SessionState.SignedIn)?.session
            return if (session == null) {
                Result.Failure(AppError.Unauthorized)
            } else {
                projects.refreshDetail(session.userId, projectId)
            }
        }
    }
