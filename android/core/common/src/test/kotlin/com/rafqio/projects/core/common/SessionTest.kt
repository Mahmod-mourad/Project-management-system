package com.rafqio.projects.core.common

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class SessionTest {
    @Test
    fun `printing a session never prints the token`() {
        val session = Session(token = "secret-jwt", userId = "u1", tenantId = "t1", role = "member")

        assertFalse("secret-jwt" in session.toString())
        assertFalse("secret-jwt" in SessionState.SignedIn(session).toString())
    }
}
