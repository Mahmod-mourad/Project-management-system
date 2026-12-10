package com.rafqio.projects.core.network

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class HttpClientTest {
    // OkHttp's default is 10 s. The prod server sleeps on the free tier and
    // can take most of a minute to answer its first call.
    @Test
    fun `timeouts are set, not left at OkHttp's defaults`() {
        val client = createOkHttpClient()

        assertEquals(15_000, client.connectTimeoutMillis)
        assertEquals(60_000, client.readTimeoutMillis)
        assertEquals(30_000, client.writeTimeoutMillis)
    }

    // A bad URL fails where the app starts, with a message, not inside
    // Retrofit on the first screen that injects it.
    @Test
    fun `an api config needs a full URL ending in a slash`() {
        assertThrows<IllegalArgumentException> { ApiConfig(baseUrl = "http://10.0.2.2:3001") }
        assertThrows<IllegalArgumentException> { ApiConfig(baseUrl = "not a url/") }
        ApiConfig(baseUrl = "http://10.0.2.2:3001/")
    }
}
