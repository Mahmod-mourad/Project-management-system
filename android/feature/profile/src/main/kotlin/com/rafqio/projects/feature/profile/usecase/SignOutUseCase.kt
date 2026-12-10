package com.rafqio.projects.feature.profile.usecase

import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.feature.profile.domain.ProfileRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/** How long signing out waits for the server before carrying on without it. */
internal const val LOG_OUT_WAIT_MILLIS = 3_000L

/**
 * Signing out always works, online or not. The server is told first, while
 * the token is still there to say who is leaving; leaving the screen halfway
 * doesn't leave the person signed in.
 */
internal class SignOutUseCase
    @Inject
    constructor(
        private val profiles: ProfileRepository,
        private val sessions: SessionRepository,
    ) {
        suspend operator fun invoke() =
            withContext(NonCancellable) {
                withTimeoutOrNull(LOG_OUT_WAIT_MILLIS) { profiles.logOut() }
                sessions.signOut()
            }
    }
