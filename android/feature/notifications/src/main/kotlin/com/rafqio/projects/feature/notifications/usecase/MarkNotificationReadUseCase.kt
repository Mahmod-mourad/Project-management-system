package com.rafqio.projects.feature.notifications.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.notifications.domain.NotificationRepository
import javax.inject.Inject

internal class MarkNotificationReadUseCase
    @Inject
    constructor(
        private val notifications: NotificationRepository,
        private val sessions: SessionRepository,
    ) {
        suspend operator fun invoke(notificationId: String): Result<Unit, AppError> {
            val session = (sessions.state.value as? SessionState.SignedIn)?.session
            return if (session ==
                null
            ) {
                Result.Failure(AppError.Unauthorized)
            } else {
                notifications.markRead(session.userId, notificationId)
            }
        }
    }
