package com.rafqio.projects.feature.projects.usecase

import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.projects.domain.ProjectDetail
import com.rafqio.projects.feature.projects.domain.ProjectRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import javax.inject.Inject

internal class ObserveProjectUseCase
    @Inject
    constructor(
        private val projects: ProjectRepository,
        private val sessions: SessionRepository,
    ) {
        operator fun invoke(projectId: String): Flow<ProjectDetail?> {
            val session = (sessions.state.value as? SessionState.SignedIn)?.session
            return if (session == null) emptyFlow() else projects.savedDetail(session.userId, projectId)
        }
    }
