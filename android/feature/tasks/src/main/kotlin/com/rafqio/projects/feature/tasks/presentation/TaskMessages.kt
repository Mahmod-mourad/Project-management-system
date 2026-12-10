package com.rafqio.projects.feature.tasks.presentation

import androidx.annotation.StringRes
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.feature.tasks.R

@StringRes
internal fun AppError.tasksMessage(): Int =
    when (this) {
        AppError.Offline -> R.string.tasks_error_offline
        AppError.Timeout -> R.string.tasks_error_timeout
        AppError.ExternalFailure -> R.string.tasks_error_server_down
        AppError.RateLimited -> R.string.tasks_error_rate_limited
        AppError.Forbidden -> R.string.tasks_error_forbidden
        AppError.Unauthorized,
        AppError.NotFound,
        is AppError.Validation,
        is AppError.Conflict,
        AppError.Unexpected,
        -> R.string.tasks_error_unexpected
    }
