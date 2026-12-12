package com.rafqio.projects.feature.profile.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.network.createOkHttpClient
import com.rafqio.projects.core.network.createRetrofit
import com.rafqio.projects.feature.profile.ACME
import com.rafqio.projects.feature.profile.domain.Profile
import com.rafqio.projects.feature.profile.domain.ProfileEdit
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ProfileRepositoryImplTest {
    private val server = MockWebServer()

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private fun repository() =
        ProfileRepositoryImpl(createRetrofit(server.url("/"), createOkHttpClient()).create(ProfileApi::class.java))

    private fun reply(
        body: String,
        code: Int = 200,
    ) = server.enqueue(
        MockResponse
            .Builder()
            .code(code)
            .body(body)
            .build(),
    )

    private fun sent(): String {
        val request = server.takeRequest()
        return "${request.method} ${request.url.encodedPath} ${request.body?.utf8().orEmpty()}".trim()
    }

    @Test
    fun `reads the profile, treating empty columns as empty text`() =
        runTest {
            reply("""{"email":"a@b.co","role":"admin","full_name":"A","phone":null,"is_platform_admin":false}""")

            assertEquals(Result.Success(Profile("a@b.co", "admin", "A", "", "")), repository().profile())
            assertEquals("GET /auth/profile", sent())
        }

    @Test
    fun `reads the organisation and its counts`() =
        runTest {
            reply("""{"id":"t","name":"Acme","status":"active"}""")
            reply("""{"users":3,"projects":2,"tasks":9}""")

            assertEquals(Result.Success(ACME), repository().organisation("t"))
            assertEquals("GET /tenants/t", sent())
            assertEquals("GET /tenants/t/stats", sent())
        }

    @Test
    fun `updates only the three fields a person owns`() =
        runTest {
            reply("""{"email":"a@b.co","role":"member","full_name":"New"}""")

            repository().update("u1", ProfileEdit("New", "", "Sales"))

            assertEquals(
                """PATCH /users/u1 {"full_name":"New","phone":"","department":"Sales"}""",
                sent(),
            )
        }

    @Test
    fun `changes the password with the server's field names`() =
        runTest {
            reply("""{"message":"ok"}""", code = 201)

            assertEquals(Result.Success(null), repository().changePassword("old-pass", "new-pass"))
            assertEquals(
                """POST /auth/change-password {"current_password":"old-pass","new_password":"new-pass"}""",
                sent(),
            )
        }

    @Test
    fun `a password change hands back the token that replaces the ended one`() =
        runTest {
            reply("""{"message":"Password changed","access_token":"jwt-2"}""", code = 201)

            assertEquals(Result.Success("jwt-2"), repository().changePassword("old-pass", "new-pass"))
        }

    @Test
    fun `the last administrator's deletion is a Conflict`() =
        runTest {
            reply("""{"statusCode":409}""", code = 409)

            assertEquals(Result.Failure(AppError.Conflict(reason = null)), repository().deleteAccount("pw"))
            assertEquals("""POST /auth/delete-account {"password":"pw"}""", sent())
        }

    @Test
    fun `logs out`() =
        runTest {
            reply("""{"message":"Logged out successfully"}""", code = 201)

            assertEquals(Result.Success(Unit), repository().logOut())
            assertEquals("POST /auth/logout", sent())
        }

    @Test
    fun `no request prints a password or personal data`() {
        val printed =
            listOf(
                ChangePasswordRequest("old-secret", "new-secret"),
                DeleteAccountRequest("old-secret"),
                UpdateProfileRequest("Nour Adel", "0100", "Design"),
                ProfileDto("nour@example.com", "member", "Nour Adel"),
            ).joinToString()

        listOf("secret", "Nour", "0100", "@").forEach { assertFalse(it in printed, it) }
    }
}
