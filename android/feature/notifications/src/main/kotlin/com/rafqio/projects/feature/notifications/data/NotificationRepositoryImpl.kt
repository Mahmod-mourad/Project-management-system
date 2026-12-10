package com.rafqio.projects.feature.notifications.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.fetchRows
import com.rafqio.projects.core.common.map
import com.rafqio.projects.core.common.wholePages
import com.rafqio.projects.core.database.SavedDocuments
import com.rafqio.projects.core.network.apiCall
import com.rafqio.projects.feature.notifications.domain.NOTIFICATIONS_PAGE_SIZE
import com.rafqio.projects.feature.notifications.domain.NotificationList
import com.rafqio.projects.feature.notifications.domain.NotificationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private const val LIST = "notifications"

/** What is kept on the phone: the server's rows, as they came. */
@Serializable
internal data class SavedNotifications(
    @SerialName("notifications") val notifications: List<NotificationDto>,
    @SerialName("hasMore") val hasMore: Boolean,
)

@Singleton
internal class NotificationRepositoryImpl
    @Inject
    constructor(
        private val api: NotificationsApi,
        private val documents: SavedDocuments,
    ) : NotificationRepository {
        /** One writer of the list at a time, so a refresh can't undo a "read". */
        private val writing = Mutex()

        override fun saved(userId: String): Flow<NotificationList?> =
            documents.observe(userId, LIST).map { body ->
                body?.let(::decode)?.let { saved ->
                    NotificationList(saved.notifications.map { it.toNotification() }, saved.hasMore)
                }
            }

        override suspend fun refresh(userId: String): Result<Unit, AppError> =
            writing.withLock {
                val wanted = wholePages(savedList(userId)?.notifications?.size ?: 0, NOTIFICATIONS_PAGE_SIZE)
                fetchRows(wanted) { limit, offset -> apiCall { api.notifications(limit, offset) } }
                    // Something added between two requests shifts a row into both.
                    .map { save(userId, SavedNotifications(it.rows.distinctBy { row -> row.id }, it.hasMore)) }
            }

        override suspend fun loadMore(userId: String): Result<Unit, AppError> =
            writing.withLock {
                val soFar = savedList(userId)?.notifications.orEmpty()
                apiCall { api.notifications(NOTIFICATIONS_PAGE_SIZE, offset = soFar.size) }.map { page ->
                    val all = (soFar + page).distinctBy { it.id }
                    // A page with nothing new is a server that ignores paging; asking again can't help.
                    val hasMore = page.size == NOTIFICATIONS_PAGE_SIZE && all.size > soFar.size
                    save(userId, SavedNotifications(all, hasMore))
                }
            }

        override suspend fun markRead(
            userId: String,
            notificationId: String,
        ): Result<Unit, AppError> =
            apiCall { api.markRead(notificationId) }.map { markSaved(userId) { it.id == notificationId } }

        override suspend fun markAllRead(userId: String): Result<Unit, AppError> =
            apiCall { api.markAllRead() }.map { markSaved(userId) { true } }

        private suspend fun markSaved(
            userId: String,
            which: (NotificationDto) -> Boolean,
        ) = writing.withLock {
            val saved = savedList(userId) ?: return@withLock
            val marked = saved.notifications.map { if (which(it)) it.copy(read = true) else it }
            save(userId, saved.copy(notifications = marked))
        }

        private suspend fun savedList(userId: String): SavedNotifications? =
            documents.observe(userId, LIST).first()?.let(::decode)

        /** Null for a copy an older version of the app saved; the next refresh replaces it. */
        private fun decode(body: String): SavedNotifications? =
            try {
                Json.decodeFromString<SavedNotifications>(body)
            } catch (_: SerializationException) {
                null
            }

        private suspend fun save(
            userId: String,
            list: SavedNotifications,
        ) = documents.save(userId, LIST, Json.encodeToString(list))
    }
