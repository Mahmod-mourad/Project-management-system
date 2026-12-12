package com.rafqio.projects.feature.profile.domain

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result

internal interface ProfileRepository {
    suspend fun profile(): Result<Profile, AppError>

    suspend fun organisation(tenantId: String): Result<Organisation, AppError>

    suspend fun update(
        userId: String,
        edit: ProfileEdit,
    ): Result<Profile, AppError>

    /** On success, the token that replaces the current one; null if the server sent none. */
    suspend fun changePassword(
        current: String,
        new: String,
    ): Result<String?, AppError>

    suspend fun deleteAccount(password: String): Result<Unit, AppError>

    suspend fun logOut(): Result<Unit, AppError>
}
