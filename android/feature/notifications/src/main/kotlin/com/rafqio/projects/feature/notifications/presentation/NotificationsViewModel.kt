package com.rafqio.projects.feature.notifications.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.CachedLoader
import com.rafqio.projects.core.common.CachedState
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.notifications.domain.Notification
import com.rafqio.projects.feature.notifications.domain.NotificationList
import com.rafqio.projects.feature.notifications.usecase.LoadMoreNotificationsUseCase
import com.rafqio.projects.feature.notifications.usecase.MarkAllNotificationsReadUseCase
import com.rafqio.projects.feature.notifications.usecase.MarkNotificationReadUseCase
import com.rafqio.projects.feature.notifications.usecase.ObserveNotificationsUseCase
import com.rafqio.projects.feature.notifications.usecase.RefreshNotificationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

internal data class NotificationsUiState(
    val loadingMore: Boolean = false,
    val loadMoreError: AppError? = null,
    val markingAll: Boolean = false,
    val markAllError: AppError? = null,
)

@HiltViewModel
internal class NotificationsViewModel
    @Inject
    constructor(
        observe: ObserveNotificationsUseCase,
        refresh: RefreshNotificationsUseCase,
        private val loadMoreNotifications: LoadMoreNotificationsUseCase,
        private val markRead: MarkNotificationReadUseCase,
        private val markAll: MarkAllNotificationsReadUseCase,
    ) : ViewModel() {
        private val loader = CachedLoader(viewModelScope, observe()) { refresh() }
        val list: StateFlow<CachedState<NotificationList>> = loader.state

        private val mutableState = MutableStateFlow(NotificationsUiState())
        val state: StateFlow<NotificationsUiState> = mutableState.asStateFlow()

        /** Pull to refresh, retry, and coming back to the screen. */
        fun onRefresh() {
            mutableState.update { it.copy(loadMoreError = null, markAllError = null) }
            loader.refresh()
        }

        /** Nobody waits for this: if it fails, the notification is simply still unread. */
        fun onOpened(notification: Notification) {
            if (!notification.read) viewModelScope.launch { markRead(notification.id) }
        }

        fun onMarkAll() {
            if (mutableState.value.markingAll) return
            mutableState.update { it.copy(markingAll = true, markAllError = null) }
            viewModelScope.launch {
                val result = markAll()
                mutableState.update { it.copy(markingAll = false, markAllError = (result as? Result.Failure)?.error) }
            }
        }

        fun onLoadMore() {
            if (mutableState.value.loadingMore || list.value.refreshing) return
            mutableState.update { it.copy(loadingMore = true, loadMoreError = null) }
            viewModelScope.launch {
                val result = loadMoreNotifications()
                if (result is Result.Success) loader.clearError()
                mutableState.update {
                    it.copy(loadingMore = false, loadMoreError = (result as? Result.Failure)?.error)
                }
            }
        }
    }
