package com.rafqio.projects.core.network

import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import retrofit2.Invocation
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import javax.inject.Inject

/**
 * Sends the session's token and organisation to the API, and only to the API: the same client
 * may later fetch images from another host, which must never see it. OkHttp
 * drops the header itself if the API redirects to another host.
 *
 * A 401 from the API on a call that sent a token means the server no longer
 * accepts it (it expired, or the account is gone), so the session ends. Calls
 * marked [Unauthenticated] send no token and never end a session.
 *
 * While the session is still Loading nothing is sent; the app's navigation
 * holds every screen until it isn't.
 */
class AuthInterceptor
    @Inject
    constructor(
        config: ApiConfig,
        private val sessions: SessionRepository,
    ) : Interceptor {
        private val api: HttpUrl = config.baseUrl.toHttpUrl()

        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            val session = (sessions.state.value as? SessionState.SignedIn)?.session
            if (session == null || !request.url.isOn(api) || request.isUnauthenticated()) return chain.proceed(request)

            val token = session.token
            val signed =
                request
                    .newBuilder()
                    .header("Authorization", "Bearer $token")
                    .header("x-tenant-id", session.tenantId)
                    .build()
            val response = chain.proceed(signed)
            // After redirects this is the final answer: only the API's own 401 ends the session.
            if (response.code == HTTP_UNAUTHORIZED && response.request.url.isOn(api)) sessions.expire(token)
            return response
        }

        private fun HttpUrl.isOn(other: HttpUrl) = scheme == other.scheme && host == other.host && port == other.port

        private fun Request.isUnauthenticated() =
            tag(Invocation::class.java)?.method()?.isAnnotationPresent(Unauthenticated::class.java) == true
    }
