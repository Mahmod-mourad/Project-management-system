package com.rafqio.projects.feature.profile.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.profile.domain.Profile
import com.rafqio.projects.feature.profile.domain.ProfileEdit
import com.rafqio.projects.feature.profile.domain.ProfileRepository
import javax.inject.Inject

internal class UpdateProfileUseCase
    @Inject
    constructor(
        private val profiles: ProfileRepository,
        private val sessions: SessionRepository,
    ) {
        suspend operator fun invoke(edit: ProfileEdit): Result<Profile, AppError> {
            val session =
                (sessions.state.value as? SessionState.SignedIn)?.session
                    ?: return Result.Failure(AppError.Unauthorized)
            val trimmed =
                ProfileEdit(edit.fullName.trim(), edit.phone.trim(), edit.department.trim())
            return profiles.update(session.userId, trimmed)
        }
    }
