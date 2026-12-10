package com.rafqio.projects.feature.projects.presentation

import androidx.annotation.StringRes
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.feature.projects.R

/** Why the form could not load or save. */
@StringRes
internal fun AppError.formMessage(): Int =
    when (this) {
        AppError.Offline -> R.string.projects_error_offline
        AppError.Timeout -> R.string.projects_error_timeout
        AppError.ExternalFailure -> R.string.projects_error_server_down
        AppError.RateLimited -> R.string.projects_error_rate_limited
        AppError.Forbidden -> R.string.projects_error_forbidden
        AppError.NotFound -> R.string.projects_error_gone
        is AppError.Validation, is AppError.Conflict -> R.string.projects_error_refused
        AppError.Unauthorized, AppError.Unexpected -> R.string.projects_error_unexpected
    }
