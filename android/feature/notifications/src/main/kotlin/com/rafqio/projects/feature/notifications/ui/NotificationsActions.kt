package com.rafqio.projects.feature.notifications.ui

import com.rafqio.projects.feature.notifications.domain.Notification

internal data class NotificationsActions(
    val onRefresh: () -> Unit = {},
    val onOpen: (Notification) -> Unit = {},
    val onMarkAll: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
)
