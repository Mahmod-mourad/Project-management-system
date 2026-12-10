package com.rafqio.projects.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.CachedLoader
import com.rafqio.projects.core.common.CachedState
import com.rafqio.projects.feature.dashboard.domain.Summary
import com.rafqio.projects.feature.dashboard.usecase.ObserveSummaryUseCase
import com.rafqio.projects.feature.dashboard.usecase.RefreshSummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
internal class DashboardViewModel
    @Inject
    constructor(
        observe: ObserveSummaryUseCase,
        refresh: RefreshSummaryUseCase,
    ) : ViewModel() {
        private val loader = CachedLoader(viewModelScope, observe()) { refresh() }
        val state: StateFlow<CachedState<Summary>> = loader.state

        fun refresh() = loader.refresh()
    }
