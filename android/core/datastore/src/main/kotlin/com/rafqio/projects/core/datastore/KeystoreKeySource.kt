package com.rafqio.projects.core.datastore

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * An AES-256 key generated inside the Android Keystore: the app can use it
 * but never read it out, so a copy of the app's files alone can't recover
 * the token. Not bound to the lock screen, so changing the PIN keeps it.
 */
internal class KeystoreKeySource : KeySource {
    override fun key(): SecretKey = (keyStore().getKey(ALIAS, null) as? SecretKey) ?: generate()

    override fun reset() = keyStore().deleteEntry(ALIAS)

    private fun keyStore() = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    private fun generate(): SecretKey {
        val spec =
            KeyGenParameterSpec
                .Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).run {
            init(spec)
            generateKey()
        }
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "session_token"
        const val KEY_BITS = 256
    }
}
