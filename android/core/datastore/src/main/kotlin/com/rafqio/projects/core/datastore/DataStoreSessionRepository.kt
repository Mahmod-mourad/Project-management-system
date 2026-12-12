package com.rafqio.projects.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.ProviderException
import java.util.logging.Logger

/**
 * The session in memory, with DataStore as the copy on disk. Memory is what
 * callers read, so a sign-in is visible the moment [signIn] returns; every
 * change goes through [lock], so a sign-in and a late 401 can't interleave.
 *
 * Every failure fails closed: a disk or Keystore error never leaves the app
 * signed in when it shouldn't be, and never leaves [state] stuck on Loading.
 */
internal class DataStoreSessionRepository(
    private val store: DataStore<Preferences>,
    private val cipher: TokenCipher,
    private val scope: CoroutineScope,
) : SessionRepository {
    private val lock = Mutex()
    private val current = MutableStateFlow<SessionState>(SessionState.Loading)
    override val state: StateFlow<SessionState> = current.asStateFlow()

    init {
        scope.launch {
            lock.withLock { if (current.value == SessionState.Loading) current.value = load() }
        }
    }

    override suspend fun signIn(session: Session): Result<Unit, AppError> =
        lock.withLock {
            val saved = seal(session.token)?.let { save(it, session) } ?: false
            if (saved) current.value = SessionState.SignedIn(session)
            if (saved) Result.Success(Unit) else Result.Failure(AppError.Unexpected)
        }

    override suspend fun signOut() = lock.withLock { clear() }

    override suspend fun renew(
        oldToken: String,
        newToken: String,
    ) = lock.withLock {
        val session = (current.value as? SessionState.SignedIn)?.session
        if (session?.token == oldToken) {
            val next = session.copy(token = newToken)
            // A failed save keeps the old token, which still works until it expires.
            if (seal(newToken)?.let { save(it, next) } == true) current.value = SessionState.SignedIn(next)
        }
    }

    override suspend fun rotate(
        userId: String,
        newToken: String,
    ) = lock.withLock {
        val session = (current.value as? SessionState.SignedIn)?.session
        if (session?.userId == userId) {
            val next = session.copy(token = newToken)
            // If this fails, the next start finds the dead token and asks for a login.
            seal(newToken)?.let { save(it, next) }
            current.value = SessionState.SignedIn(next)
        }
    }

    override fun expire(token: String) {
        scope.launch {
            lock.withLock {
                val now = current.value
                if (now is SessionState.SignedIn && now.session.token == token) clear()
            }
        }
    }

    private suspend fun load(): SessionState =
        try {
            read(store.data.first())
        } catch (e: IOException) {
            log.warning("session read failed: ${e::class.simpleName}")
            SessionState.SignedOut
        }

    private suspend fun save(
        sealed: String,
        session: Session,
    ): Boolean =
        try {
            store.edit {
                it[TOKEN] = sealed
                it[USER_ID] = session.userId
                it[TENANT_ID] = session.tenantId
                it[ROLE] = session.role
            }
            true
        } catch (e: IOException) {
            log.warning("session save failed: ${e::class.simpleName}")
            false
        }

    // Memory first: from here on no request carries the token, whatever the
    // disk does. If the disk write fails, the next start may find the old
    // token; after a sign-out the server refuses it.
    private suspend fun clear() {
        current.value = SessionState.SignedOut
        try {
            // Signing out replaces the screen, which cancels whoever asked.
            withContext(NonCancellable) { store.edit { it.clear() } }
        } catch (e: IOException) {
            log.warning("session clear failed: ${e::class.simpleName}")
        }
    }

    // Any piece missing or unreadable means signed out, never half a session.
    private fun read(stored: Preferences): SessionState {
        val token = stored[TOKEN]?.let(::unseal)
        val identity = listOfNotNull(stored[USER_ID], stored[TENANT_ID], stored[ROLE])
        return if (token != null && identity.size == IDENTITY_VALUES) {
            val (userId, tenantId, role) = identity
            SessionState.SignedIn(Session(token, userId, tenantId, role))
        } else {
            SessionState.SignedOut
        }
    }

    private fun seal(token: String): String? =
        try {
            cipher.encrypt(token)
        } catch (e: GeneralSecurityException) {
            log.warning("session seal failed: ${e::class.simpleName}")
            null
        } catch (e: ProviderException) {
            log.warning("session seal failed: ${e::class.simpleName}")
            null
        }

    // A key the Keystore lost or broke (an OS bug, app data partly cleared)
    // or a damaged value: the token is unreadable, so the user signs in
    // again. These are the failures decrypt is documented to throw; anything
    // else is a bug and should crash.
    private fun unseal(sealed: String): String? =
        try {
            cipher.decrypt(sealed)
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: ProviderException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

    internal companion object {
        val TOKEN = stringPreferencesKey("token")
        val USER_ID = stringPreferencesKey("user_id")
        val ROLE = stringPreferencesKey("role")
        val TENANT_ID = stringPreferencesKey("tenant_id")
        private const val IDENTITY_VALUES = 3
        private val log = Logger.getLogger("session")
    }
}
