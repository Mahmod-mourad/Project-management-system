package com.rafqio.projects.feature.projects.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.CachedLoader
import com.rafqio.projects.core.common.CachedState
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.projects.domain.ProjectList
import com.rafqio.projects.feature.projects.domain.ProjectSummary
import com.rafqio.projects.feature.projects.usecase.CanManageProjectsUseCase
import com.rafqio.projects.feature.projects.usecase.LoadMoreProjectsUseCase
import com.rafqio.projects.feature.projects.usecase.ObserveProjectsUseCase
import com.rafqio.projects.feature.projects.usecase.RefreshProjectsUseCase
import com.rafqio.projects.feature.projects.usecase.SearchProjectsUseCase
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
internal const val PROJECT_SEARCH_PAUSE_MILLIS = 400L

internal data class ProjectsUiState(
    val search: String = "",
    /** What the server found for [search]; null while the saved list is on screen. */
    val found: CachedState<List<ProjectSummary>>? = null,
    val loadingMore: Boolean = false,
    val loadMoreError: AppError? = null,
)

@HiltViewModel
internal class ProjectsViewModel
    @Inject
    constructor(
        observe: ObserveProjectsUseCase,
        refresh: RefreshProjectsUseCase,
        private val loadMoreProjects: LoadMoreProjectsUseCase,
        private val searchProjects: SearchProjectsUseCase,
        canManageProjects: CanManageProjectsUseCase,
    ) : ViewModel() {
        val canManage: Boolean = canManageProjects()

        private val loader = CachedLoader(viewModelScope, observe()) { refresh() }
        val list: StateFlow<CachedState<ProjectList>> = loader.state

        private val mutableState = MutableStateFlow(ProjectsUiState())
        val state: StateFlow<ProjectsUiState> = mutableState.asStateFlow()
        private var searching: Job? = null

        fun onSearch(text: String) {
            mutableState.update { it.copy(search = text) }
            searching?.cancel()
            if (text.isBlank()) {
                mutableState.update { it.copy(found = null) }
            } else {
                search(pause = true)
            }
        }

        fun onRefresh() {
            mutableState.update { it.copy(loadMoreError = null) }
            if (mutableState.value.search.isBlank()) loader.refresh() else search(pause = false)
        }

        /** Coming back to the screen: the numbers may have moved on. A search is left as it is. */
        fun onResume() {
            if (mutableState.value.search.isBlank()) loader.refresh()
        }

        fun onLoadMore() {
            if (mutableState.value.loadingMore || list.value.refreshing) return
            mutableState.update { it.copy(loadingMore = true, loadMoreError = null) }
            viewModelScope.launch {
                val result = loadMoreProjects()
                if (result is Result.Success) loader.clearError()
                mutableState.update {
                    it.copy(loadingMore = false, loadMoreError = (result as? Result.Failure)?.error)
                }
            }
        }

        private fun search(pause: Boolean) {
            searching?.cancel()
            searching =
                viewModelScope.launch {
                    if (pause) delay(PROJECT_SEARCH_PAUSE_MILLIS)
                    // Asking the same thing again keeps its results on screen while it runs.
                    val before =
                        mutableState.value.found
                            ?.data
                            .takeUnless { pause }
                    mutableState.update { it.copy(found = CachedState(before)) }
                    val found =
                        when (val result = searchProjects(mutableState.value.search)) {
                            is Result.Success -> CachedState(result.value, refreshing = false)
                            is Result.Failure -> CachedState(before, refreshing = false, error = result.error)
                        }
                    mutableState.update { it.copy(found = found) }
                }
        }
    }
