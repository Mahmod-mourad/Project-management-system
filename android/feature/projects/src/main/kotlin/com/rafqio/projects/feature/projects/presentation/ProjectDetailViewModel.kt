package com.rafqio.projects.feature.projects.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.CachedLoader
import com.rafqio.projects.core.common.CachedState
import com.rafqio.projects.feature.projects.domain.ProjectDetail
import com.rafqio.projects.feature.projects.usecase.CanManageProjectsUseCase
import com.rafqio.projects.feature.projects.usecase.ObserveProjectUseCase
import com.rafqio.projects.feature.projects.usecase.RefreshProjectUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** The name the route's property is saved under. */
internal const val PROJECT_ID_ARGUMENT = "projectId"

@HiltViewModel
internal class ProjectDetailViewModel
    @Inject
    constructor(
        arguments: SavedStateHandle,
        observe: ObserveProjectUseCase,
        refresh: RefreshProjectUseCase,
        canManageProjects: CanManageProjectsUseCase,
    ) : ViewModel() {
        val canManage: Boolean = canManageProjects()

        private val projectId: String = checkNotNull(arguments[PROJECT_ID_ARGUMENT])
        private val loader = CachedLoader(viewModelScope, observe(projectId)) { refresh(projectId) }
        val state: StateFlow<CachedState<ProjectDetail>> = loader.state

        fun refresh() = loader.refresh()
    }
