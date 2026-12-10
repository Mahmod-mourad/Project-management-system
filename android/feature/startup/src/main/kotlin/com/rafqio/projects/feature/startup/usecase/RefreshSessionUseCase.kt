package com.rafqio.projects.feature.startup.usecase

import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.feature.startup.domain.StartupRepository
import com.rafqio.projects.feature.startup.domain.TimeSource
import kotlinx.coroutines.flow.first
import javax.inject.Inject

internal const val REFRESH_AFTER_MILLIS = 24 * 60 * 60 * 1000L

/**
 * Someone who opens the app now and then stays signed in. A token that
 * doesn't say its age is refreshed too. A failure changes nothing: the old
 * token works until it expires, and a 401 ends the session on its own.
 */
internal class RefreshSessionUseCase
    @Inject
    constructor(
        private val startup: StartupRepository,
        private val sessions: SessionRepository,
        private val time: TimeSource,
    ) {
        suspend operator fun invoke() {
            val state = sessions.state.first { it != SessionState.Loading }
            val token = (state as? SessionState.SignedIn)?.session?.token
            if (token != null && isDayOld(token)) {
                val fresh = startup.newToken()
                if (fresh is Result.Success) sessions.renew(token, fresh.value)
            }
        }

        private fun isDayOld(token: String): Boolean {
            val issuedAt = startup.issuedAtMillis(token) ?: return true
            return time.nowMillis() - issuedAt >= REFRESH_AFTER_MILLIS
        }
    }
