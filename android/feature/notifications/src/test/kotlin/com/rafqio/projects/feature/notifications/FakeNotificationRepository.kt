package com.rafqio.projects.feature.notifications

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.core.testing.FakeSessions
import com.rafqio.projects.feature.notifications.domain.Notification
import com.rafqio.projects.feature.notifications.domain.NotificationList
import com.rafqio.projects.feature.notifications.domain.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow

internal fun signedIn() = FakeSessions(initial = SessionState.SignedIn(Session("t", "me", "org", "member")))

internal fun notification(
    id: String,
    read: Boolean = false,
) = Notification(id, "Title $id", "Message $id", read, sentAt = null, target = null)

internal class FakeNotificationRepository : NotificationRepository {
    val list = MutableStateFlow<NotificationList?>(null)
    var failure: AppError? = null
    val marked = mutableListOf<String>()
    var markedAll = 0

    private fun result(): Result<Unit, AppError> = failure?.let { Result.Failure(it) } ?: Result.Success(Unit)

    override fun saved(userId: String) = list

    override suspend fun refresh(userId: String) = result()

    override suspend fun loadMore(userId: String) = result()

    override suspend fun markRead(
        userId: String,
        notificationId: String,
    ): Result<Unit, AppError> {
        marked += notificationId
        return result()
    }

    override suspend fun markAllRead(userId: String): Result<Unit, AppError> {
        markedAll++
        return result()
    }
}
