package com.rafqio.projects.feature.tasks.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.tasks.domain.Task
import com.rafqio.projects.feature.tasks.usecase.LoadMoreMyTasksUseCase
import com.rafqio.projects.feature.tasks.usecase.ObserveMyTasksUseCase
import com.rafqio.projects.feature.tasks.usecase.RefreshMyTasksUseCase
import com.rafqio.projects.feature.tasks.usecase.SearchMyTasksUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** How long typing has to pause before the search is sent. */
internal const val SEARCH_PAUSE_MILLIS = 400L

@HiltViewModel
internal class MyTasksViewModel
    @Inject
    constructor(
        observe: ObserveMyTasksUseCase,
        private val refreshTasks: RefreshMyTasksUseCase,
        private val loadMoreTasks: LoadMoreMyTasksUseCase,
        private val searchTasks: SearchMyTasksUseCase,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(MyTasksUiState())
        val state: StateFlow<MyTasksUiState> = mutableState.asStateFlow()

        private var saved: List<Task> = emptyList()
        private var refreshedOnce = false
        private var failure: Int? = null
        private var searching: Job? = null

        init {
            viewModelScope.launch {
                observe().collect {
                    saved = it
                    showSaved()
                }
            }
            refresh()
        }

        fun onEvent(event: MyTasksEvent) {
            when (event) {
                MyTasksEvent.Refresh -> if (mutableState.value.search.isBlank()) refresh() else search(pause = false)
                MyTasksEvent.LoadMore -> loadMore()
                is MyTasksEvent.SearchChanged -> typed(event.text)
            }
        }

        /** Coming back to the screen: a task may have changed, in the list or in the search. */
        fun onResume() {
            refresh()
            if (mutableState.value.search.isNotBlank()) search(pause = false)
        }

        private fun typed(text: String) {
            mutableState.update { it.copy(search = text) }
            if (text.isBlank()) {
                searching?.cancel()
                mutableState.update { it.copy(notice = failure) }
                showSaved()
            } else {
                search(pause = true)
            }
        }

        private fun search(pause: Boolean) {
            searching?.cancel()
            searching =
                viewModelScope.launch {
                    if (pause) delay(SEARCH_PAUSE_MILLIS)
                    mutableState.update { it.copy(content = TasksContent.Loading, notice = null) }
                    val content =
                        when (val result = searchTasks(mutableState.value.search)) {
                            is Result.Success -> result.value.toContent(none = TasksContent.NothingFound)
                            is Result.Failure -> TasksContent.Failed(result.error.tasksMessage())
                        }
                    mutableState.update { it.copy(content = content) }
                }
        }

        private fun refresh() {
            if (mutableState.value.refreshing) return
            mutableState.update { it.copy(refreshing = true, loadMoreError = null) }
            viewModelScope.launch {
                val result = refreshTasks()
                refreshedOnce = true
                failure = (result as? Result.Failure)?.error?.tasksMessage()
                val more = (result as? Result.Success)?.value ?: mutableState.value.canLoadMore
                mutableState.update {
                    // The notice is about the saved list, not about search results.
                    val notice = if (it.search.isBlank()) failure else null
                    it.copy(refreshing = false, notice = notice, canLoadMore = more)
                }
                showSaved()
            }
        }

        private fun loadMore() {
            val now = mutableState.value
            if (now.loadingMore || now.refreshing || !now.canLoadMore) return
            mutableState.update { it.copy(loadingMore = true, loadMoreError = null) }
            viewModelScope.launch {
                val result = loadMoreTasks()
                if (result is Result.Success) failure = null
                mutableState.update {
                    when (result) {
                        is Result.Success -> it.copy(loadingMore = false, canLoadMore = result.value, notice = null)
                        is Result.Failure -> it.copy(loadingMore = false, loadMoreError = result.error.tasksMessage())
                    }
                }
            }
        }

        /** What the saved copy means, which depends on whether a refresh has answered yet. */
        private fun showSaved() {
            if (mutableState.value.search.isNotBlank()) return
            val problem = failure
            val content =
                when {
                    saved.isNotEmpty() -> TasksContent.Tasks(saved)
                    !refreshedOnce -> TasksContent.Loading
                    problem != null -> TasksContent.Failed(problem)
                    else -> TasksContent.Empty
                }
            mutableState.update { it.copy(content = content) }
        }

        private fun List<Task>.toContent(none: TasksContent) = if (isEmpty()) none else TasksContent.Tasks(this)
    }
