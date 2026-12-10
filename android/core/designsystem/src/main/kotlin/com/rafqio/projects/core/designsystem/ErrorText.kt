package com.rafqio.projects.core.designsystem

import androidx.annotation.StringRes
import com.rafqio.projects.core.common.AppError

/** The words for a failure to load something. A form has its own, closer to what was typed. */
@StringRes
fun AppError.loadMessage(): Int =
    when (this) {
        AppError.Offline -> R.string.design_error_offline
        AppError.Timeout -> R.string.design_error_timeout
        AppError.ExternalFailure -> R.string.design_error_server_down
        AppError.RateLimited -> R.string.design_error_rate_limited
        AppError.Forbidden -> R.string.design_error_forbidden
        AppError.NotFound -> R.string.design_error_not_found
        AppError.Unauthorized,
        is AppError.Validation,
        is AppError.Conflict,
        AppError.Unexpected,
        -> R.string.design_error_unexpected
    }
