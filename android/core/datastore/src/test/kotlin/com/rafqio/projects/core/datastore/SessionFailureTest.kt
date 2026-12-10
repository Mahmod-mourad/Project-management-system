package com.rafqio.projects.core.datastore

import androidx.datastore.preferences.core.emptyPreferences
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/**
 * Every failure fails closed. The repository runs in the test's own scope,
 * so an exception escaping a launch fails the test instead of vanishing.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionFailureTest {
    @TempDir
    lateinit var dir: File

    private val session = Session(token = "jwt-1", userId = "u1", tenantId = "t1", role = "member")

    @Test
    fun `a disk that can't be read at start means signed out, not stuck loading`() =
        runTest {
            val sessions = DataStoreSessionRepository(InMemoryStore(failReads = true), ReversibleCipher, this)
            advanceUntilIdle()

            assertEquals(SessionState.SignedOut, sessions.state.value)
        }

    @Test
    fun `a Keystore that can't seal makes sign in fail and saves nothing`() =
        runTest {
            val disk = InMemoryStore()
            val sessions = DataStoreSessionRepository(disk, BrokenEncryptCipher, this)
            advanceUntilIdle()

            val result = sessions.signIn(session)

            assertEquals(Result.Failure(AppError.Unexpected), result)
            assertEquals(SessionState.SignedOut, sessions.state.value)
            assertEquals(emptyPreferences(), disk.current.value)
        }

    @Test
    fun `a disk that can't be written makes sign in fail and leaves the state as it was`() =
        runTest {
            val sessions = DataStoreSessionRepository(InMemoryStore(failWrites = true), ReversibleCipher, this)
            advanceUntilIdle()

            val result = sessions.signIn(session)

            assertEquals(Result.Failure(AppError.Unexpected), result)
            assertEquals(SessionState.SignedOut, sessions.state.value)
        }

    @Test
    fun `sign out ends the session in memory even when the disk write fails`() =
        runTest {
            val disk = InMemoryStore()
            val sessions = DataStoreSessionRepository(disk, ReversibleCipher, this)
            sessions.signIn(session)
            disk.failWrites = true

            sessions.signOut()

            assertEquals(SessionState.SignedOut, sessions.state.value)
        }

    @Test
    fun `a 401 ends the session even when the disk write fails, without a crash`() =
        runTest {
            val disk = InMemoryStore()
            val sessions = DataStoreSessionRepository(disk, ReversibleCipher, this)
            sessions.signIn(session)
            disk.failWrites = true

            sessions.expire("jwt-1")
            advanceUntilIdle()

            assertEquals(SessionState.SignedOut, sessions.state.value)
        }

    @Test
    fun `a damaged session file means signed out`() =
        runTest {
            val file = File(dir, "session.preferences_pb").apply { writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)) }
            val sessions =
                DataStoreSessionRepository(
                    sessionDataStore(backgroundScope) { file },
                    ReversibleCipher,
                    backgroundScope,
                )

            assertEquals(SessionState.SignedOut, sessions.state.first { it != SessionState.Loading })
        }
}
