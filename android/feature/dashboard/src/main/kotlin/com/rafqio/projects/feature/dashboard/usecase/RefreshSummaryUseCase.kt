package com.rafqio.projects.feature.dashboard.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.dashboard.domain.DashboardRepository
import javax.inject.Inject

internal class RefreshSummaryUseCase
    @Inject
    constructor(
        private val dashboard: DashboardRepository,
        private val sessions: SessionRepository,
    ) {
        suspend operator fun invoke(): Result<Unit, AppError> {
            val session = (sessions.state.value as? SessionState.SignedIn)?.session
            return if (session == null) Result.Failure(AppError.Unauthorized) else dashboard.refresh(session.userId)
        }
    }
