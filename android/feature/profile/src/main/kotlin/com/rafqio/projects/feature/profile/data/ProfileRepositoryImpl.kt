package com.rafqio.projects.feature.profile.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.andThen
import com.rafqio.projects.core.common.map
import com.rafqio.projects.core.network.apiCall
import com.rafqio.projects.feature.profile.domain.Organisation
import com.rafqio.projects.feature.profile.domain.Profile
import com.rafqio.projects.feature.profile.domain.ProfileEdit
import com.rafqio.projects.feature.profile.domain.ProfileRepository
import javax.inject.Inject

internal class ProfileRepositoryImpl
    @Inject
    constructor(
        private val api: ProfileApi,
    ) : ProfileRepository {
        override suspend fun profile(): Result<Profile, AppError> = apiCall { api.profile() }.map { it.toProfile() }

        override suspend fun organisation(tenantId: String): Result<Organisation, AppError> =
            apiCall { api.tenant(tenantId) }.andThen { tenant ->
                apiCall { api.tenantStats(tenantId) }.map {
                    Organisation(tenant.name, members = it.users, projects = it.projects, tasks = it.tasks)
                }
            }

        override suspend fun update(
            userId: String,
            edit: ProfileEdit,
        ): Result<Profile, AppError> {
            val body = UpdateProfileRequest(edit.fullName, edit.phone, edit.department)
            return apiCall { api.update(userId, body) }.map { it.toProfile() }
        }

        override suspend fun changePassword(
            current: String,
            new: String,
        ): Result<String?, AppError> =
            apiCall { api.changePassword(ChangePasswordRequest(current, new)) }.map { it.accessToken }

        override suspend fun deleteAccount(password: String): Result<Unit, AppError> =
            apiCall { api.deleteAccount(DeleteAccountRequest(password)) }

        override suspend fun logOut(): Result<Unit, AppError> = apiCall { api.logOut() }
    }

private fun ProfileDto.toProfile() =
    Profile(
        email = email,
        role = role,
        fullName = fullName.orEmpty(),
        phone = phone.orEmpty(),
        department = department.orEmpty(),
    )
