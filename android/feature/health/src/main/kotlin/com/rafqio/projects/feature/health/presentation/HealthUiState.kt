package com.rafqio.projects.feature.health.presentation

import androidx.annotation.StringRes
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.feature.health.R
import com.rafqio.projects.feature.health.domain.ServerStatus

internal sealed interface HealthUiState {
    data object Checking : HealthUiState

    /** Still checking after a few seconds: the server is most likely asleep. */
    data object Waking : HealthUiState

    data class Ready(
        val status: ServerStatus,
    ) : HealthUiState

    data class Error(
        @param:StringRes val message: Int,
        val canRetry: Boolean,
    ) : HealthUiState
}

/** No else branch: a new AppError kind does not compile until it has a message here. */
internal fun AppError.toUiState(): HealthUiState.Error =
    when (this) {
        AppError.Offline -> HealthUiState.Error(R.string.health_error_offline, canRetry = true)
        AppError.Timeout -> HealthUiState.Error(R.string.health_error_timeout, canRetry = true)
        AppError.ExternalFailure -> HealthUiState.Error(R.string.health_error_server_down, canRetry = true)
        AppError.RateLimited -> HealthUiState.Error(R.string.health_error_rate_limited, canRetry = true)
        // A GET with no input and no token: these mean the server is broken,
        // and asking again is safe.
        is AppError.Validation,
        AppError.Unauthorized,
        AppError.Forbidden,
        AppError.NotFound,
        is AppError.Conflict,
        AppError.Unexpected,
        -> HealthUiState.Error(R.string.health_error_unexpected, canRetry = true)
    }
