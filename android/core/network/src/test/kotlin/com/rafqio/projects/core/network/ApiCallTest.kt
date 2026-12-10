package com.rafqio.projects.core.network

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import retrofit2.http.DELETE
import retrofit2.http.GET
import java.io.IOException
import java.net.UnknownServiceException
import java.util.concurrent.TimeUnit
import java.util.logging.Handler
import java.util.logging.LogRecord
import java.util.logging.Logger
import javax.net.ssl.SSLHandshakeException
import kotlin.coroutines.cancellation.CancellationException

class ApiCallTest {
    @Serializable
    data class Car(
        val name: String,
    )

    interface CarApi {
        @GET("car")
        suspend fun car(): Car

        @DELETE("car")
        suspend fun delete()
    }

    private val server = MockWebServer()

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private fun api(client: okhttp3.OkHttpClient = createOkHttpClient()): CarApi =
        createRetrofit(server.url("/"), client).create(CarApi::class.java)

    private fun reply(
        code: Int,
        body: String = "{}",
    ) = server.enqueue(
        MockResponse
            .Builder()
            .code(code)
            .body(body)
            .build(),
    )

    @Test
    fun `a 200 parses, and a field the app doesn't know is ignored`() =
        runTest {
            reply(200, """{"name":"Corolla","added_later":true}""")

            assertEquals(Result.Success(Car("Corolla")), apiCall { api().car() })
        }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("statuses")
    fun `each status becomes its kind`(
        status: Int,
        expected: AppError,
    ) = runTest {
        reply(status)

        assertEquals(Result.Failure(expected), apiCall { api().car() })
    }

    @Test
    fun `a body that doesn't parse is unexpected`() =
        runTest {
            reply(200, """{"model":"Corolla"}""")

            assertEquals(Result.Failure(AppError.Unexpected), apiCall { api().car() })
        }

    @Test
    fun `broken JSON is unexpected`() =
        runTest {
            reply(200, "{")

            assertEquals(Result.Failure(AppError.Unexpected), apiCall { api().car() })
        }

    // The backend answers some deletes with 204 and no body. Declared as
    // Unit, Retrofit accepts that; declared with a body type it throws, and
    // that is a bug in the declaration, so it stays an exception.
    @Test
    fun `a 204 on a Unit endpoint succeeds`() =
        runTest {
            reply(204, body = "")

            assertEquals(Result.Success(Unit), apiCall { api().delete() })
        }

    @Test
    fun `an unexpected failure logs its type, never its message`() =
        runTest {
            val logged = mutableListOf<String>()
            val capture =
                object : Handler() {
                    override fun publish(record: LogRecord) {
                        logged += record.message
                    }

                    override fun flush() = Unit

                    override fun close() = Unit
                }
            val logger = Logger.getLogger(API_CALL_LOGGER)
            logger.addHandler(capture)
            try {
                reply(200, """{"secret_token":"abc123"}""")
                apiCall { api().car() }
                reply(500)
                apiCall { api().car() }
            } finally {
                logger.removeHandler(capture)
            }

            assertEquals(2, logged.size)
            // A required field is missing: kotlinx.serialization.MissingFieldException.
            assertTrue(logged[0].endsWith("MissingFieldException"), logged[0])
            assertTrue(logged[1].contains("500"), logged[1])
            assertTrue(logged.none { it.contains("abc123") }, logged.toString())
        }

    @Test
    fun `a server that answers too slowly is a timeout`() =
        runTest {
            server.enqueue(
                MockResponse
                    .Builder()
                    .body("""{"name":"Corolla"}""")
                    .headersDelay(2, TimeUnit.SECONDS)
                    .build(),
            )
            val impatient = createOkHttpClient().newBuilder().readTimeout(200, TimeUnit.MILLISECONDS).build()

            assertEquals(Result.Failure(AppError.Timeout), apiCall { api(impatient).car() })
        }

    @Test
    fun `no server at all is offline`() =
        runTest {
            val carApi = api()
            server.close()

            assertEquals(Result.Failure(AppError.Offline), apiCall { carApi.car() })
        }

    // Both are IOExceptions, but the network is fine: the app's config or the
    // server's certificate is wrong. "You're offline" would send the user
    // looking for a problem they don't have.
    @ParameterizedTest
    @MethodSource("misconfigurations")
    fun `a refused cleartext call or a bad certificate is unexpected, not offline`(failure: IOException) =
        runTest {
            assertEquals(Result.Failure(AppError.Unexpected), apiCall<Unit> { throw failure })
        }

    @Test
    fun `cancellation is never turned into an error`() =
        runTest {
            assertThrows<CancellationException> {
                apiCall<Unit> { throw CancellationException("screen closed") }
            }
        }

    companion object {
        @JvmStatic
        fun misconfigurations() =
            listOf(
                UnknownServiceException("CLEARTEXT communication to 10.0.2.2 not permitted"),
                SSLHandshakeException("certificate expired"),
            )

        @JvmStatic
        fun statuses() =
            listOf(
                Arguments.of(400, AppError.Validation(emptyMap())),
                Arguments.of(401, AppError.Unauthorized),
                Arguments.of(403, AppError.Forbidden),
                Arguments.of(404, AppError.NotFound),
                Arguments.of(409, AppError.Conflict(reason = null)),
                Arguments.of(429, AppError.RateLimited),
                Arguments.of(500, AppError.Unexpected),
                Arguments.of(502, AppError.ExternalFailure),
                Arguments.of(503, AppError.ExternalFailure),
                Arguments.of(504, AppError.ExternalFailure),
                Arguments.of(418, AppError.Unexpected),
            )
    }
}
