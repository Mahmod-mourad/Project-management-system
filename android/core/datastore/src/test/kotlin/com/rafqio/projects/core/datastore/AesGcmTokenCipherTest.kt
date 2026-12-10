package com.rafqio.projects.core.datastore

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.security.GeneralSecurityException
import java.util.Base64
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

/** The real sealing, with a software AES key in place of the Keystore's. */
class AesGcmTokenCipherTest {
    private val keys = SoftwareKeys()
    private val cipher = AesGcmTokenCipher(keys)

    @Test
    fun `a sealed token opens to the same token`() {
        assertEquals("jwt-1", cipher.decrypt(cipher.encrypt("jwt-1")))
    }

    @Test
    fun `the sealed form never contains the token`() {
        val sealed = Base64.getDecoder().decode(cipher.encrypt("jwt-secret")).toString(Charsets.ISO_8859_1)

        assertFalse("jwt-secret" in sealed)
    }

    @Test
    fun `the same token seals differently each time`() {
        assertNotEquals(cipher.encrypt("jwt-1"), cipher.encrypt("jwt-1"))
    }

    @Test
    fun `a changed byte fails to open instead of opening to something else`() {
        val bytes = Base64.getDecoder().decode(cipher.encrypt("jwt-1"))
        bytes[bytes.size - 1] = (bytes[bytes.size - 1] + 1).toByte()

        assertThrows<GeneralSecurityException> { cipher.decrypt(Base64.getEncoder().encodeToString(bytes)) }
    }

    @Test
    fun `a value too short to hold an IV fails with an error the repository handles`() {
        assertThrows<IllegalArgumentException> { cipher.decrypt(Base64.getEncoder().encodeToString(ByteArray(4))) }
    }

    @Test
    fun `a key that can't seal is replaced once, then sealing works`() {
        keys.next = SecretKeySpec(ByteArray(7), "AES")

        val sealed = cipher.encrypt("jwt-1")

        assertEquals(1, keys.resets)
        assertEquals("jwt-1", cipher.decrypt(sealed))
    }

    @Test
    fun `a new key that still can't seal is an error, not a loop`() {
        keys.next = SecretKeySpec(ByteArray(7), "AES")
        keys.afterReset = SecretKeySpec(ByteArray(7), "AES")

        assertThrows<GeneralSecurityException> { cipher.encrypt("jwt-1") }
        assertEquals(1, keys.resets)
    }

    private class SoftwareKeys : KeySource {
        var next: SecretKey = generate()
        var afterReset: SecretKey? = null
        var resets = 0

        override fun key() = next

        override fun reset() {
            resets++
            next = afterReset ?: generate()
        }

        private fun generate() = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    }
}
