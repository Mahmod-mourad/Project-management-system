package com.rafqio.projects.feature.health.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.health.domain.HealthRepository
import com.rafqio.projects.feature.health.domain.ServerStatus
import javax.inject.Inject

/** Asks the server whether it is up. */
internal class CheckServerUseCase
    @Inject
    constructor(
        private val repository: HealthRepository,
    ) {
        suspend operator fun invoke(): Result<ServerStatus, AppError> = repository.check()
    }
