package com.rafqio.projects.feature.profile.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.profile.domain.ProfileRepository
import javax.inject.Inject

internal class ChangePasswordUseCase
    @Inject
    constructor(
        private val profiles: ProfileRepository,
    ) {
        suspend operator fun invoke(
            current: String,
            new: String,
        ): Result<Unit, AppError> = profiles.changePassword(current, new)
    }
