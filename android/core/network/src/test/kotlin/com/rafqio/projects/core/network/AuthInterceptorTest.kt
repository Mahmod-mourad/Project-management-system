package com.rafqio.projects.core.network

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import kotlinx.coroutines.flow.MutableStateFlow
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.POST

class AuthInterceptorTest {
    private val api = MockWebServer()
    private val elsewhere = MockWebServer()
    private val sessions = FakeSessions()
    private lateinit var client: OkHttpClient

    @BeforeEach
    fun start() {
        api.start()
        elsewhere.start()
        client =
            OkHttpClient.Builder().addInterceptor(AuthInterceptor(ApiConfig(api.url("/").toString()), sessions)).build()
    }

    @AfterEach
    fun stop() {
        api.close()
        elsewhere.close()
    }

    private fun call(
        server: MockWebServer,
        code: Int = 200,
    ) {
        server.enqueue(MockResponse.Builder().code(code).build())
        client.newCall(Request.Builder().url(server.url("/x")).build()).execute().close()
    }

    @Test
    fun `signed in, calls to the API carry the token and the organisation`() {
        sessions.state.value = SessionState.SignedIn(Session("jwt-1", "u1", "t1", "member"))

        call(api)

        val sent = api.takeRequest()
        assertEquals("Bearer jwt-1", sent.headers["Authorization"])
        assertEquals("t1", sent.headers["x-tenant-id"])
    }

    @Test
    fun `signed out, no token is sent`() {
        sessions.state.value = SessionState.SignedOut

        call(api)

        assertNull(api.takeRequest().headers["Authorization"])
    }

    @Test
    fun `the token never goes to another host`() {
        sessions.state.value = SessionState.SignedIn(Session("jwt-1", "u1", "t1", "member"))

        call(elsewhere)

        val sent = elsewhere.takeRequest()
        assertNull(sent.headers["Authorization"])
        assertNull(sent.headers["x-tenant-id"])
    }

    @Test
    fun `a 401 on a call that sent a token expires that token`() {
        sessions.state.value = SessionState.SignedIn(Session("jwt-1", "u1", "t1", "member"))

        call(api, code = 401)

        assertEquals(listOf("jwt-1"), sessions.expired)
    }

    @Test
    fun `a 401 on a call with no token, like a wrong password, signs nobody out`() {
        sessions.state.value = SessionState.SignedOut

        call(api, code = 401)

        assertEquals(emptyList<String>(), sessions.expired)
    }

    @Test
    fun `a 403 is not a session problem`() {
        sessions.state.value = SessionState.SignedIn(Session("jwt-1", "u1", "t1", "member"))

        call(api, code = 403)

        assertEquals(emptyList<String>(), sessions.expired)
    }

    @Test
    fun `the token never goes to another host on the same port`() {
        sessions.state.value = SessionState.SignedIn(Session("jwt-1", "u1", "t1", "member"))
        val otherName = if (api.hostName == "localhost") "127.0.0.1" else "localhost"
        api.enqueue(MockResponse.Builder().build())

        client
            .newCall(
                Request
                    .Builder()
                    .url(
                        api
                            .url("/x")
                            .newBuilder()
                            .host(otherName)
                            .build(),
                    ).build(),
            ).execute()
            .close()

        assertNull(api.takeRequest().headers["Authorization"])
    }

    @Test
    fun `a redirect to another host arrives without the token`() {
        sessions.state.value = SessionState.SignedIn(Session("jwt-1", "u1", "t1", "member"))
        api.enqueue(
            MockResponse
                .Builder()
                .code(302)
                .addHeader("Location", elsewhere.url("/y"))
                .build(),
        )
        elsewhere.enqueue(MockResponse.Builder().build())

        client.newCall(Request.Builder().url(api.url("/x")).build()).execute().close()

        assertNull(elsewhere.takeRequest().headers["Authorization"])
    }

    @Test
    fun `a 401 from a host the API redirected to signs nobody out`() {
        sessions.state.value = SessionState.SignedIn(Session("jwt-1", "u1", "t1", "member"))
        api.enqueue(
            MockResponse
                .Builder()
                .code(302)
                .addHeader("Location", elsewhere.url("/y"))
                .build(),
        )
        elsewhere.enqueue(MockResponse.Builder().code(401).build())

        client.newCall(Request.Builder().url(api.url("/x")).build()).execute().close()

        assertEquals(emptyList<String>(), sessions.expired)
    }

    @Test
    fun `while the session is still loading, no token is sent and a 401 ends nothing`() {
        sessions.state.value = SessionState.Loading

        call(api, code = 401)

        assertNull(api.takeRequest().headers["Authorization"])
        assertEquals(emptyList<String>(), sessions.expired)
    }

    @Test
    fun `a login call sends no token, and its 401 signs nobody out`() {
        sessions.state.value = SessionState.SignedIn(Session("jwt-1", "u1", "t1", "member"))
        api.enqueue(MockResponse.Builder().code(401).build())

        retrofit().login().execute()

        assertNull(api.takeRequest().headers["Authorization"])
        assertEquals(emptyList<String>(), sessions.expired)
    }

    @Test
    fun `an unmarked Retrofit call still carries the token`() {
        sessions.state.value = SessionState.SignedIn(Session("jwt-1", "u1", "t1", "member"))
        api.enqueue(MockResponse.Builder().build())

        retrofit().profile().execute()

        assertEquals("Bearer jwt-1", api.takeRequest().headers["Authorization"])
    }

    private fun retrofit() =
        Retrofit
            .Builder()
            .baseUrl(api.url("/"))
            .client(client)
            .build()
            .create(AuthApi::class.java)

    private interface AuthApi {
        @Unauthenticated
        @POST("auth/login")
        fun login(): Call<ResponseBody>

        @GET("auth/profile")
        fun profile(): Call<ResponseBody>
    }

    private class FakeSessions : SessionRepository {
        override val state = MutableStateFlow<SessionState>(SessionState.Loading)
        val expired = mutableListOf<String>()

        override suspend fun signIn(session: Session): Result<Unit, AppError> = Result.Success(Unit)

        override suspend fun signOut() = Unit

        override suspend fun renew(
            oldToken: String,
            newToken: String,
        ) = Unit

        override suspend fun rotate(
            userId: String,
            newToken: String,
        ) = Unit

        override fun expire(token: String) {
            expired += token
        }
    }
}
