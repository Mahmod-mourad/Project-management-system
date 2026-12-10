package com.rafqio.projects.feature.notifications.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.CachedState
import com.rafqio.projects.core.designsystem.ScreenList
import com.rafqio.projects.core.designsystem.SecondaryButton
import com.rafqio.projects.core.designsystem.cached
import com.rafqio.projects.core.designsystem.loadMessage
import com.rafqio.projects.feature.notifications.R
import com.rafqio.projects.feature.notifications.domain.NotificationList
import com.rafqio.projects.feature.notifications.domain.NotificationTarget
import com.rafqio.projects.feature.notifications.presentation.NotificationsUiState
import com.rafqio.projects.feature.notifications.presentation.NotificationsViewModel

@Composable
internal fun NotificationsScreen(
    canOpen: () -> Boolean,
    onOpenTask: (String) -> Unit,
    onOpenProject: (String) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val list by viewModel.list.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onRefresh()
        onPauseOrDispose {}
    }
    val actions =
        NotificationsActions(
            onRefresh = viewModel::onRefresh,
            onOpen = { notification ->
                // A tap that opens nothing must not mark it read either.
                if (canOpen()) {
                    viewModel.onOpened(notification)
                    when (val target = notification.target) {
                        is NotificationTarget.Task -> onOpenTask(target.id)
                        is NotificationTarget.Project -> onOpenProject(target.id)
                        null -> Unit
                    }
                }
            },
            onMarkAll = viewModel::onMarkAll,
            onLoadMore = viewModel::onLoadMore,
        )
    NotificationsContent(list, state, actions)
}

@Composable
internal fun NotificationsContent(
    list: CachedState<NotificationList>,
    state: NotificationsUiState,
    actions: NotificationsActions,
) = ScreenList(
    title = stringResource(R.string.notifications_title),
    refreshing = list.refreshing && list.data != null,
    onRefresh = actions.onRefresh,
) {
    cached(list, actions.onRefresh) { saved ->
        if (saved.notifications.isEmpty()) item { Text(stringResource(R.string.notifications_empty)) }
        // Unread ones can be further down than what is loaded.
        if (saved.hasMore || saved.notifications.any { !it.read }) {
            item {
                ListButton(R.string.notifications_mark_all, state.markAllError, !state.markingAll, actions.onMarkAll)
            }
        }
        items(saved.notifications, key = { it.id }) { NotificationCard(it) { actions.onOpen(it) } }
        if (saved.hasMore) {
            item {
                val enabled = !state.loadingMore && !list.refreshing
                ListButton(R.string.notifications_load_more, state.loadMoreError, enabled, actions.onLoadMore)
            }
        }
    }
}

/** A button in the list, with why it didn't work next to it. */
@Composable
private fun ListButton(
    label: Int,
    error: AppError?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    SecondaryButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(label))
    }
    // Always there, so a screen reader hears the text when it arrives.
    Text(
        text = error?.let { stringResource(it.loadMessage()) }.orEmpty(),
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
