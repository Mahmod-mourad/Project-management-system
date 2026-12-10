package com.rafqio.projects.feature.profile.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.profile.domain.Organisation
import com.rafqio.projects.feature.profile.domain.Profile
import com.rafqio.projects.feature.profile.domain.ProfileRepository
import javax.inject.Inject

/** [organisation] is null when only that part couldn't be loaded. */
internal data class ProfileOverview(
    val profile: Profile,
    val organisation: Organisation?,
)

internal class LoadProfileUseCase
    @Inject
    constructor(
        private val profiles: ProfileRepository,
        private val sessions: SessionRepository,
    ) {
        suspend operator fun invoke(): Result<ProfileOverview, AppError> {
            val session =
                (sessions.state.value as? SessionState.SignedIn)?.session
                    ?: return Result.Failure(AppError.Unauthorized)
            return when (val profile = profiles.profile()) {
                is Result.Failure -> profile
                is Result.Success -> {
                    val organisation = profiles.organisation(session.tenantId) as? Result.Success
                    Result.Success(ProfileOverview(profile.value, organisation?.value))
                }
            }
        }
    }
