package com.rafqio.projects.feature.projects.usecase

import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.core.common.canManageProjects
import javax.inject.Inject

internal class CanManageProjectsUseCase
    @Inject
    constructor(
        private val sessions: SessionRepository,
    ) {
        operator fun invoke(): Boolean =
            (sessions.state.value as? SessionState.SignedIn)?.session?.canManageProjects == true
    }
