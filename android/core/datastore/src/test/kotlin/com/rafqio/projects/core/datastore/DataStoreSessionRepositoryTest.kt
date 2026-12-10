package com.rafqio.projects.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreSessionRepositoryTest {
    @TempDir
    lateinit var dir: File

    private val session = Session(token = "jwt-1", userId = "u1", tenantId = "t1", role = "member")

    private var store: DataStore<Preferences>? = null

    /** One store per test, shared by every repository the test makes: a second one reads what the first saved. */
    private fun TestScope.store(): DataStore<Preferences> =
        store ?: sessionDataStore(backgroundScope) { File(dir, "session.preferences_pb") }.also { store = it }

    private fun TestScope.repository(
        cipher: TokenCipher = ReversibleCipher,
        scope: CoroutineScope = backgroundScope,
        store: DataStore<Preferences> = store(),
    ) = DataStoreSessionRepository(store = store, cipher = cipher, scope = scope)

    private suspend fun DataStoreSessionRepository.settled() = state.first { it != SessionState.Loading }

    @Test
    fun `starts signed out when nothing is stored`() =
        runTest {
            assertEquals(SessionState.SignedOut, repository().settled())
        }

    @Test
    fun `sign in is visible as soon as it returns`() =
        runTest {
            val sessions = repository()

            val result = sessions.signIn(session)

            assertEquals(Result.Success(Unit), result)
            assertEquals(SessionState.SignedIn(session), sessions.state.value)
        }

    @Test
    fun `a saved session is there on the next start`() =
        runTest {
            repository().signIn(session)

            assertEquals(SessionState.SignedIn(session), repository().settled())
        }

    @Test
    fun `the token is stored as the cipher sealed it, never as plain text`() =
        runTest {
            repository().signIn(session)

            val stored = store().data.first()[DataStoreSessionRepository.TOKEN]
            assertEquals(ReversibleCipher.encrypt("jwt-1"), stored)
        }

    @Test
    fun `sign out clears the session, now and on the next start`() =
        runTest {
            val sessions = repository()
            sessions.signIn(session)

            sessions.signOut()

            assertEquals(SessionState.SignedOut, sessions.state.value)
            assertEquals(SessionState.SignedOut, repository().settled())
        }

    @Test
    fun `a stored token that can't be decrypted means signed out, not a crash`() =
        runTest {
            store().edit {
                it[DataStoreSessionRepository.TOKEN] = "sealed"
                it[DataStoreSessionRepository.USER_ID] = "u1"
                it[DataStoreSessionRepository.ROLE] = "member"
                it[DataStoreSessionRepository.TENANT_ID] = "t1"
            }

            assertEquals(SessionState.SignedOut, repository(cipher = BrokenDecryptCipher).settled())
        }

    @Test
    fun `half a stored session means signed out`() =
        runTest {
            store().edit {
                it[DataStoreSessionRepository.TOKEN] = ReversibleCipher.encrypt("jwt-1")
                it[DataStoreSessionRepository.ROLE] = "member"
                it[DataStoreSessionRepository.TENANT_ID] = "t1"
            }

            assertEquals(SessionState.SignedOut, repository().settled())
        }

    @Test
    fun `a 401 on the current token signs out, now and on the next start`() =
        runTest {
            val sessions = repository()
            sessions.signIn(session)

            sessions.expire("jwt-1")

            assertEquals(SessionState.SignedOut, sessions.state.first { it is SessionState.SignedOut })
            assertEquals(SessionState.SignedOut, repository().settled())
        }

    @Test
    fun `a late 401 on an old token leaves the new session alone`() =
        runTest {
            val sessions = repository(scope = this, store = InMemoryStore())
            sessions.signIn(session)
            val next = session.copy(token = "jwt-2")
            sessions.signIn(next)

            sessions.expire("jwt-1")
            advanceUntilIdle()

            assertEquals(SessionState.SignedIn(next), sessions.state.value)
        }

    @Test
    fun `renewing swaps the token, now and on the next start`() =
        runTest {
            val sessions = repository()
            sessions.signIn(session)

            sessions.renew("jwt-1", "jwt-2")

            val renewed = SessionState.SignedIn(session.copy(token = "jwt-2"))
            assertEquals(renewed, sessions.state.value)
            assertEquals(renewed, repository().settled())
        }

    @Test
    fun `a refresh that arrives after sign out doesn't bring the session back`() =
        runTest {
            val sessions = repository()
            sessions.signIn(session)
            sessions.signOut()

            sessions.renew("jwt-1", "jwt-2")

            assertEquals(SessionState.SignedOut, sessions.state.value)
            assertEquals(SessionState.SignedOut, repository().settled())
        }

    @Test
    fun `a refresh of an older token leaves a newer sign in alone`() =
        runTest {
            val sessions = repository()
            val next = session.copy(token = "jwt-9")
            sessions.signIn(next)

            sessions.renew("jwt-1", "jwt-2")

            assertEquals(SessionState.SignedIn(next), sessions.state.value)
        }

    @Test
    fun `a forced rotation replaces whatever token the same user holds, and is saved`() =
        runTest {
            val sessions = repository()
            sessions.signIn(session.copy(token = "jwt-refreshed"))

            sessions.rotate("u1", "jwt-3")

            val rotated = SessionState.SignedIn(session.copy(token = "jwt-3"))
            assertEquals(rotated, sessions.state.value)
            assertEquals(rotated, repository().settled())
        }

    @Test
    fun `a forced rotation leaves another user, or nobody, alone`() =
        runTest {
            val sessions = repository()
            sessions.signIn(session)

            sessions.rotate("someone-else", "jwt-3")
            assertEquals(SessionState.SignedIn(session), sessions.state.value)

            sessions.signOut()
            sessions.rotate("u1", "jwt-3")
            assertEquals(SessionState.SignedOut, sessions.state.value)
        }
}
