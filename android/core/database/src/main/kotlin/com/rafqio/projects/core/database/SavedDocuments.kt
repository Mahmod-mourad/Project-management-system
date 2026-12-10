package com.rafqio.projects.core.database

import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.core.common.SignedOutCleanup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * One saved text per person and name. A repository keeps the server's JSON
 * here and reads it back; nothing queries inside it.
 */
class SavedDocuments internal constructor(
    private val dao: DocumentDao,
    private val sessions: SessionRepository,
) : SignedOutCleanup {
    private val writing = Mutex()

    fun observe(
        userId: String,
        name: String,
    ): Flow<String?> = dao.observe(userId, name).distinctUntilChanged()

    /**
     * Keeps [body] only while [userId] is still the one signed in, so an
     * answer that arrives after signing out is not left on the phone.
     */
    suspend fun save(
        userId: String,
        name: String,
        body: String,
    ) = writing.withLock {
        val session = (sessions.state.value as? SessionState.SignedIn)?.session
        if (session?.userId == userId) dao.save(Document(userId, name, body))
    }

    suspend fun remove(
        userId: String,
        name: String,
    ) = writing.withLock { dao.remove(userId, name) }

    override suspend fun clear() = writing.withLock { dao.removeAll() }
}
