package com.rafqio.projects.feature.auth.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.network.createOkHttpClient
import com.rafqio.projects.core.network.createRetrofit
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class AuthRepositoryImplTest {
    private val server = MockWebServer()

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private fun repository() =
        AuthRepositoryImpl(createRetrofit(server.url("/"), createOkHttpClient()).create(AuthApi::class.java))

    private fun reply(
        code: Int,
        body: String = AUTH_RESULT,
    ) = server.enqueue(
        MockResponse
            .Builder()
            .code(code)
            .body(body)
            .build(),
    )

    private fun sentJson(): JsonObject = Json.parseToJsonElement(server.takeRequest().body!!.utf8()).jsonObject

    @Test
    fun `logs in with POST auth-login and keeps what the server returned`() =
        runTest {
            reply(200)

            val result = repository().logIn("nour@example.com", "Password123!")

            assertEquals(Result.Success(Session("jwt-1", "user-uuid", "tenant-uuid", "member")), result)
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/auth/login", request.url.encodedPath)
        }

    @Test
    fun `sends the email and password in the server's field names`() =
        runTest {
            reply(200)

            repository().logIn("nour@example.com", "Password123!")

            val sent = sentJson()
            assertEquals("nour@example.com", sent["email"]?.jsonPrimitive?.content)
            assertEquals("Password123!", sent["password"]?.jsonPrimitive?.content)
        }

    @Test
    fun `a wrong password is Unauthorized`() =
        runTest {
            reply(401, """{"statusCode":401,"message":"Invalid email or password"}""")

            assertEquals(Result.Failure(AppError.Unauthorized), repository().logIn("nour@example.com", "nope-nope"))
        }

    @Test
    fun `an organisation that is not active is Forbidden`() =
        runTest {
            reply(403, """{"statusCode":403,"message":"Your organisation's account is suspended"}""")

            assertEquals(Result.Failure(AppError.Forbidden), repository().logIn("nour@example.com", "Password123!"))
        }

    @Test
    fun `no connection is Offline`() =
        runTest {
            val repository = repository()
            server.close()

            assertEquals(Result.Failure(AppError.Offline), repository.logIn("nour@example.com", "Password123!"))
        }

    @Test
    fun `an answer without a token is Unexpected, never half a session`() =
        runTest {
            reply(
                200,
                """{"user":{"id":"user-uuid","email":"nour@example.com","tenant_id":"tenant-uuid","role":"member"}}""",
            )

            assertEquals(Result.Failure(AppError.Unexpected), repository().logIn("nour@example.com", "Password123!"))
        }

    @Test
    fun `requests and answers never print the password, the token, or the email`() {
        val printed =
            listOf(
                LogInRequest("nour@example.com", "Password123!"),
                AuthResponse("jwt-secret", AuthUser("user-uuid", "nour@example.com", "tenant-uuid", "member")),
            ).joinToString()

        assertFalse("Password123!" in printed)
        assertFalse("jwt-secret" in printed)
        assertFalse("nour@example.com" in printed)
    }

    private companion object {
        const val AUTH_RESULT =
            """{"access_token":"jwt-1","user":{"id":"user-uuid","email":"nour@example.com",""" +
                """"tenant_id":"tenant-uuid","role":"member"}}"""
    }
}
