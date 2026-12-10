package com.rafqio.projects.feature.dashboard.usecase

import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.dashboard.domain.DashboardRepository
import com.rafqio.projects.feature.dashboard.domain.Summary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import javax.inject.Inject

internal class ObserveSummaryUseCase
    @Inject
    constructor(
        private val dashboard: DashboardRepository,
        private val sessions: SessionRepository,
    ) {
        operator fun invoke(): Flow<Summary?> {
            val session = (sessions.state.value as? SessionState.SignedIn)?.session
            return if (session == null) emptyFlow() else dashboard.saved(session.userId)
        }
    }
