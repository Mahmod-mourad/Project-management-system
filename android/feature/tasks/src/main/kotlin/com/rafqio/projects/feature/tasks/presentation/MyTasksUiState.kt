package com.rafqio.projects.feature.tasks.presentation

import com.rafqio.projects.feature.tasks.domain.Task

internal data class MyTasksUiState(
    val search: String = "",
    val content: TasksContent = TasksContent.Loading,
    val refreshing: Boolean = false,
    /** Why the list on screen may be out of date. */
    val notice: Int? = null,
    val canLoadMore: Boolean = false,
    val loadingMore: Boolean = false,
    /** Shown next to the button, which can be a long way down the list. */
    val loadMoreError: Int? = null,
)

internal sealed interface TasksContent {
    data object Loading : TasksContent

    data object Empty : TasksContent

    data object NothingFound : TasksContent

    data class Failed(
        val message: Int,
    ) : TasksContent

    data class Tasks(
        val tasks: List<Task>,
    ) : TasksContent
}

internal sealed interface MyTasksEvent {
    data object Refresh : MyTasksEvent

    data object LoadMore : MyTasksEvent

    data class SearchChanged(
        val text: String,
    ) : MyTasksEvent
}
