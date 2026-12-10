package com.rafqio.projects.core.datastore

import java.security.GeneralSecurityException
import java.security.ProviderException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Seals the token before it touches disk. */
internal interface TokenCipher {
    fun encrypt(plain: String): String

    fun decrypt(sealed: String): String
}

/** Where the key lives. Production: the Android Keystore. Tests: a software key. */
internal interface KeySource {
    fun key(): SecretKey

    /** Throws the key away; the next [key] makes a new one. */
    fun reset()
}

/**
 * AES-256-GCM, stored as Base64 of the 12-byte IV followed by the ciphertext
 * and its 128-bit tag. A fresh IV every time, so the same token never seals
 * to the same bytes.
 *
 * If the key can't seal (some devices hand back a key that fails at first
 * use), it is replaced once. Nothing sealed with the old key is worth
 * keeping: the only thing it sealed is the session being replaced.
 */
internal class AesGcmTokenCipher(
    private val keys: KeySource,
) : TokenCipher {
    override fun encrypt(plain: String): String =
        try {
            seal(plain)
        } catch (_: GeneralSecurityException) {
            sealWithNewKey(plain)
        } catch (_: ProviderException) {
            sealWithNewKey(plain)
        }

    override fun decrypt(sealed: String): String {
        val bytes = Base64.getDecoder().decode(sealed)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, keys.key(), GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
        return String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES), Charsets.UTF_8)
    }

    private fun sealWithNewKey(plain: String): String {
        keys.reset()
        return seal(plain)
    }

    private fun seal(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, keys.key()) }
        val sealed = cipher.iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(sealed)
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
        const val IV_BYTES = 12
    }
}
