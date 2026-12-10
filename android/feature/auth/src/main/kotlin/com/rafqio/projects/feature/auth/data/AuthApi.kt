package com.rafqio.projects.feature.auth.data

import com.rafqio.projects.core.network.Unauthenticated
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST

/** Public on the server, and a 401 here is a wrong password, not an ended session. */
internal interface AuthApi {
    @Unauthenticated
    @POST("auth/login")
    suspend fun logIn(
        @Body body: LogInRequest,
    ): AuthResponse
}

@Serializable
internal data class LogInRequest(
    @SerialName("email") val email: String,
    @SerialName("password") val password: String,
) {
    // No password, no email: requests end up in logs and crash reports.
    override fun toString() = "LogInRequest"
}

@Serializable
internal data class AuthResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("user") val user: AuthUser,
) {
    override fun toString() = "AuthResponse(user=$user)"
}

/** [role] stays a string: the server may add roles, and an old app must still read them. */
@Serializable
internal data class AuthUser(
    @SerialName("id") val id: String,
    @SerialName("email") val email: String,
    @SerialName("tenant_id") val tenantId: String,
    @SerialName("role") val role: String,
) {
    override fun toString() = "AuthUser(id=$id, role=$role)"
}
