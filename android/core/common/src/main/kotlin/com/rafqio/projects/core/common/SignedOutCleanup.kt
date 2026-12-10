package com.rafqio.projects.core.common

/**
 * Something that keeps a signed-in person's data on this phone. The app runs
 * every one of them when the session ends, and again on a start with nobody
 * signed in, in case the process died before the first run finished.
 */
fun interface SignedOutCleanup {
    suspend fun clear()
}
