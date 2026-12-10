package com.rafqio.projects.feature.startup.domain

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result

internal interface StartupRepository {
    /** The oldest versionCode the server still supports. */
    suspend fun minimumVersionCode(): Result<Long, AppError>

    /** A new token for the signed-in session. */
    suspend fun newToken(): Result<String, AppError>

    /** When [token] was issued, or null if it doesn't say. */
    fun issuedAtMillis(token: String): Long?
}

internal fun interface TimeSource {
    fun nowMillis(): Long
}
