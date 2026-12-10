package com.rafqio.projects.feature.notifications.usecase

import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.notifications.domain.NotificationList
import com.rafqio.projects.feature.notifications.domain.NotificationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import javax.inject.Inject

internal class ObserveNotificationsUseCase
    @Inject
    constructor(
        private val notifications: NotificationRepository,
        private val sessions: SessionRepository,
    ) {
        operator fun invoke(): Flow<NotificationList?> {
            val session = (sessions.state.value as? SessionState.SignedIn)?.session
            return if (session == null) emptyFlow() else notifications.saved(session.userId)
        }
    }
