package com.rafqio.projects.feature.health.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.network.createOkHttpClient
import com.rafqio.projects.core.network.createRetrofit
import com.rafqio.projects.feature.health.domain.ServerStatus
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class HealthRepositoryImplTest {
    private val server = MockWebServer()

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private fun repository() =
        HealthRepositoryImpl(
            createRetrofit(server.url("/"), createOkHttpClient()).create(HealthApi::class.java),
        )

    private fun reply(
        code: Int,
        body: String,
    ) = server.enqueue(
        MockResponse
            .Builder()
            .code(code)
            .body(body)
            .build(),
    )

    @Test
    fun `calls GET health and reads ok as up`() =
        runTest {
            reply(200, """{"status":"ok"}""")

            assertEquals(Result.Success(ServerStatus.Up), repository().check())
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertEquals("/health", request.url.encodedPath)
        }

    @Test
    fun `any other status text is degraded`() =
        runTest {
            reply(200, """{"status":"starting"}""")

            assertEquals(Result.Success(ServerStatus.Degraded), repository().check())
        }

    @Test
    fun `a body without a status is unexpected, not a crash`() =
        runTest {
            reply(200, """{"healthy":true}""")

            assertEquals(Result.Failure(AppError.Unexpected), repository().check())
        }

    @Test
    fun `a server that is down maps to its error`() =
        runTest {
            reply(503, "")

            assertEquals(Result.Failure(AppError.ExternalFailure), repository().check())
        }
}
