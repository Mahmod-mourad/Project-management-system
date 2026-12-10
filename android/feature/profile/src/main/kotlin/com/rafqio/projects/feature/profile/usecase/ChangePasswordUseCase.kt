package com.rafqio.projects.feature.profile.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.profile.domain.ProfileRepository
import javax.inject.Inject

internal class ChangePasswordUseCase
    @Inject
    constructor(
        private val profiles: ProfileRepository,
        private val sessions: SessionRepository,
    ) {
        suspend operator fun invoke(
            current: String,
            new: String,
        ): Result<Unit, AppError> {
            val before = (sessions.state.value as? SessionState.SignedIn)?.session?.token
            return when (val changed = profiles.changePassword(current, new)) {
                is Result.Failure -> changed
                is Result.Success -> {
                    val fresh = changed.value
                    if (before != null && fresh != null) sessions.renew(before, fresh)
                    Result.Success(Unit)
                }
            }
        }
    }
