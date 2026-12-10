package com.rafqio.projects.feature.startup.data

import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.network.createOkHttpClient
import com.rafqio.projects.core.network.createRetrofit
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.io.encoding.Base64

class StartupRepositoryImplTest {
    private val server = MockWebServer()

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private fun repository() =
        StartupRepositoryImpl(createRetrofit(server.url("/"), createOkHttpClient()).create(StartupApi::class.java))

    private fun reply(body: String) =
        server.enqueue(
            MockResponse
                .Builder()
                .code(200)
                .body(body)
                .build(),
        )

    private fun jwt(payload: String): String {
        val encoded = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(payload.encodeToByteArray())
        return "header.$encoded.signature"
    }

    @Test
    fun `reads the minimum Android version`() =
        runTest {
            reply("""{"android":{"minSupportedVersionCode":7}}""")

            assertEquals(Result.Success(7L), repository().minimumVersionCode())
            assertEquals("/app-config", server.takeRequest().url.encodedPath)
        }

    @Test
    fun `asks for a new token with POST auth-refresh`() =
        runTest {
            reply("""{"access_token":"jwt-2"}""")

            assertEquals(Result.Success("jwt-2"), repository().newToken())
            val request = server.takeRequest()
            assertEquals("POST /auth/refresh", "${request.method} ${request.url.encodedPath}")
        }

    @Test
    fun `reads when a token was issued`() {
        assertEquals(1_700_000_000_000L, repository().issuedAtMillis(jwt("""{"sub":"u","iat":1700000000}""")))
    }

    @Test
    fun `a token it can't read has no age, and nothing crashes`() {
        val unreadable = listOf("", "abc", "a.!!!.c", jwt("not json"), jwt("[1]"), jwt("""{"iat":"soon"}"""))

        unreadable.forEach { assertEquals(null, repository().issuedAtMillis(it), it) }
    }
}
