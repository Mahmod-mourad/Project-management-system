package com.rafqio.projects.core.common

import kotlinx.coroutines.flow.StateFlow

/**
 * Who is signed in. [role] is what the server said at login, for showing or
 * hiding things; the server checks every permission again on every call.
 */
data class Session(
    val token: String,
    val userId: String,
    /** The organisation. Every call to a tenant route names it in a header. */
    val tenantId: String,
    val role: String,
) {
    // Never the token: this ends up in logs and crash reports.
    override fun toString() = "Session(userId=$userId, role=$role)"
}

sealed interface SessionState {
    /**
     * Still reading storage. The app's navigation shows nothing until this
     * ends: the network layer sends no token yet, so a call made now would
     * come back 401 for a user who is signed in.
     */
    data object Loading : SessionState

    data object SignedOut : SessionState

    data class SignedIn(
        val session: Session,
    ) : SessionState
}

/** The one place the session lives. Implemented by core/datastore. */
interface SessionRepository {
    val state: StateFlow<SessionState>

    /**
     * Saves [session]; on success [state] already shows it, so the next call
     * sends the token. A failure (the disk or the Keystore) leaves [state]
     * as it was and comes back as [AppError.Unexpected]: the server accepted
     * the login, but the app couldn't keep it.
     */
    suspend fun signIn(session: Session): Result<Unit, AppError>

    /** Ends the session in memory at once, even if the disk write fails. */
    suspend fun signOut()

    /**
     * Swaps [oldToken] for a newer one. Does nothing if [oldToken] is no longer
     * the current token, so a late refresh can't bring back a session that ended.
     */
    suspend fun renew(
        oldToken: String,
        newToken: String,
    )

    /**
     * The server ended every earlier token of [userId] and issued [newToken].
     * Takes it whatever token is held now, if that user is still signed in, and
     * keeps it in memory even if it can't be saved: the old one is dead.
     */
    suspend fun rotate(
        userId: String,
        newToken: String,
    )

    /**
     * The server rejected [token]. Signs out only if it is still the current
     * token, so a late 401 from an old session can't end a new one.
     */
    fun expire(token: String)
}
