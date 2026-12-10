package com.rafqio.projects.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.ProviderException

/** Not encryption: enough to prove the repository stores what the cipher returns. */
internal object ReversibleCipher : TokenCipher {
    override fun encrypt(plain: String) = plain.reversed() + "!"

    override fun decrypt(sealed: String) = sealed.dropLast(1).reversed()
}

/** What the Keystore does when the key is gone or broken. */
internal object BrokenDecryptCipher : TokenCipher {
    override fun encrypt(plain: String) = "sealed"

    override fun decrypt(sealed: String): String = throw GeneralSecurityException("key is gone")
}

/** A device whose Keystore fails at first use, even after a new key. */
internal object BrokenEncryptCipher : TokenCipher {
    override fun encrypt(plain: String): String = throw ProviderException("keystore failed")

    override fun decrypt(sealed: String) = sealed
}

/**
 * The real store writes on an IO thread, and advanceUntilIdle() never
 * drains backgroundScope, so a test can't see that a launched write did
 * NOT happen. This store, with the repository in the test's own scope,
 * runs on the test's scheduler, which makes "nothing happened" checkable.
 * It can also fail the way a full or broken disk does.
 */
internal class InMemoryStore(
    var failReads: Boolean = false,
    var failWrites: Boolean = false,
) : DataStore<Preferences> {
    val current = MutableStateFlow(emptyPreferences())

    override val data: Flow<Preferences> =
        flow {
            if (failReads) throw IOException("disk")
            emitAll(current)
        }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        if (failWrites) throw IOException("disk full")
        return transform(current.value).also { current.value = it }
    }
}
