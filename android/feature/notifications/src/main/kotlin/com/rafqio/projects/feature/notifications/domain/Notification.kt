package com.rafqio.projects.feature.notifications.domain

import java.time.Instant

internal data class Notification(
    val id: String,
    /** Written by the server, and shown as it came. */
    val title: String,
    val message: String,
    val read: Boolean,
    val sentAt: Instant?,
    /** What it is about; null when the server names nothing the app can open. */
    val target: NotificationTarget?,
)

internal sealed interface NotificationTarget {
    data class Task(
        val id: String,
    ) : NotificationTarget

    data class Project(
        val id: String,
    ) : NotificationTarget
}

internal data class NotificationList(
    val notifications: List<Notification>,
    val hasMore: Boolean,
)
