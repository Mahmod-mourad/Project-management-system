package com.rafqio.projects.feature.notifications.domain

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import kotlinx.coroutines.flow.Flow

internal const val NOTIFICATIONS_PAGE_SIZE = 30

internal interface NotificationRepository {
    fun saved(userId: String): Flow<NotificationList?>

    suspend fun refresh(userId: String): Result<Unit, AppError>

    /** Adds the next page to the saved list. */
    suspend fun loadMore(userId: String): Result<Unit, AppError>

    suspend fun markRead(
        userId: String,
        notificationId: String,
    ): Result<Unit, AppError>

    suspend fun markAllRead(userId: String): Result<Unit, AppError>
}
