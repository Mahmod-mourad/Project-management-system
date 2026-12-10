package com.rafqio.projects.feature.startup.usecase

import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.startup.domain.StartupRepository
import javax.inject.Inject

/**
 * True only when the server said this version is too old. No answer (offline,
 * a sleeping server) means carry on: this is a compatibility switch, not a
 * security check, and the API refuses what it must on every call.
 */
internal class IsUpdateRequiredUseCase
    @Inject
    constructor(
        private val startup: StartupRepository,
    ) {
        suspend operator fun invoke(versionCode: Long): Boolean {
            val minimum = startup.minimumVersionCode() as? Result.Success ?: return false
            return versionCode < minimum.value
        }
    }
