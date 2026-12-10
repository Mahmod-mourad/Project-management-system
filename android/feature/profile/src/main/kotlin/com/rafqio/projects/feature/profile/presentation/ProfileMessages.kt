package com.rafqio.projects.feature.profile.presentation

import androidx.annotation.StringRes
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.feature.profile.R

// No else branches: a new AppError kind does not compile until each screen
// has a message for it.

@StringRes
internal fun AppError.profileMessage(): Int =
    when (this) {
        AppError.Offline -> R.string.profile_error_offline
        AppError.Timeout -> R.string.profile_error_timeout
        AppError.ExternalFailure -> R.string.profile_error_server_down
        AppError.RateLimited -> R.string.profile_error_rate_limited
        AppError.Forbidden -> R.string.profile_error_forbidden
        is AppError.Validation -> R.string.profile_error_check_details
        AppError.Unauthorized,
        AppError.NotFound,
        is AppError.Conflict,
        AppError.Unexpected,
        -> R.string.profile_error_unexpected
    }

/** For deleting: the server answers 400 for a password that doesn't match. */
@StringRes
internal fun AppError.passwordMessage(): Int =
    if (this is AppError.Validation) R.string.profile_error_wrong_password else profileMessage()

/** For changing: 400 is a wrong current password, or a new one the server won't take. */
@StringRes
internal fun AppError.changePasswordMessage(): Int =
    if (this is AppError.Validation) R.string.profile_error_password_refused else profileMessage()

/** 409 is the server refusing to leave an organisation without an administrator. */
@StringRes
internal fun AppError.deleteMessage(): Int =
    if (this is AppError.Conflict) R.string.profile_error_still_needed else passwordMessage()
