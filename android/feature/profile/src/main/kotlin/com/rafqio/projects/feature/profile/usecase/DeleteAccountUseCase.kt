package com.rafqio.projects.feature.profile.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.feature.profile.domain.ProfileRepository
import javax.inject.Inject

/** Once the server has deleted the account, this phone forgets it too. */
internal class DeleteAccountUseCase
    @Inject
    constructor(
        private val profiles: ProfileRepository,
        private val sessions: SessionRepository,
    ) {
        suspend operator fun invoke(password: String): Result<Unit, AppError> {
            val result = profiles.deleteAccount(password)
            if (result is Result.Success) sessions.signOut()
            return result
        }
    }
