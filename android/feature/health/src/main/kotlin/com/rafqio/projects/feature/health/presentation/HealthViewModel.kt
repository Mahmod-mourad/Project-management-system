package com.rafqio.projects.feature.health.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.health.usecase.CheckServerUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** How long a check runs before the screen says the server is waking up. */
internal const val WAKE_HINT_AFTER_MILLIS = 5_000L

@HiltViewModel
internal class HealthViewModel
    @Inject
    constructor(
        private val checkServer: CheckServerUseCase,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow<HealthUiState>(HealthUiState.Checking)
        val state: StateFlow<HealthUiState> = mutableState.asStateFlow()

        private var running: Job? = null

        init {
            runCheck()
        }

        /** Ignored while a check is already running, so a double tap sends one request. */
        fun retry() = runCheck()

        private fun runCheck() {
            if (running?.isActive == true) return
            running =
                viewModelScope.launch {
                    mutableState.value = HealthUiState.Checking
                    val wakeHint =
                        launch {
                            delay(WAKE_HINT_AFTER_MILLIS)
                            mutableState.value = HealthUiState.Waking
                        }
                    val result = checkServer()
                    // Both coroutines run on Main, one at a time: once this
                    // line runs, the hint can no longer overwrite the result.
                    wakeHint.cancel()
                    mutableState.value =
                        when (result) {
                            is Result.Success -> HealthUiState.Ready(result.value)
                            is Result.Failure -> result.error.toUiState()
                        }
                }
        }
    }
