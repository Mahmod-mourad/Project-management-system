package com.rafqio.projects.feature.startup.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.feature.startup.usecase.IsUpdateRequiredUseCase
import com.rafqio.projects.feature.startup.usecase.RefreshSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

internal sealed interface StartupUiState {
    /** Also what shows while the check runs: nobody waits for it. */
    data object Continue : StartupUiState

    data object UpdateRequired : StartupUiState
}

@HiltViewModel
internal class StartupViewModel
    @Inject
    constructor(
        private val isUpdateRequired: IsUpdateRequiredUseCase,
        private val refreshSession: RefreshSessionUseCase,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow<StartupUiState>(StartupUiState.Continue)
        val state: StateFlow<StartupUiState> = mutableState.asStateFlow()
        private var started = false

        /** Safe to call again after a rotation: the work runs once. */
        fun start(versionCode: Long) {
            if (started) return
            started = true
            viewModelScope.launch { refreshSession() }
            viewModelScope.launch {
                if (isUpdateRequired(versionCode)) mutableState.value = StartupUiState.UpdateRequired
            }
        }
    }
