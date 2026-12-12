package com.rafqio.projects.feature.profile.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

internal interface ProfileApi {
    @GET("auth/profile")
    suspend fun profile(): ProfileDto

    @PATCH("users/{id}")
    suspend fun update(
        @Path("id") userId: String,
        @Body body: UpdateProfileRequest,
    ): ProfileDto

    @GET("tenants/{id}")
    suspend fun tenant(
        @Path("id") tenantId: String,
    ): TenantDto

    @GET("tenants/{id}/stats")
    suspend fun tenantStats(
        @Path("id") tenantId: String,
    ): TenantStatsDto

    @POST("auth/change-password")
    suspend fun changePassword(
        @Body body: ChangePasswordRequest,
    ): ChangePasswordResponse

    @POST("auth/delete-account")
    suspend fun deleteAccount(
        @Body body: DeleteAccountRequest,
    )

    @POST("auth/logout")
    suspend fun logOut()
}

/** The columns are nullable in the database, except email and role. */
@Serializable
internal data class ProfileDto(
    @SerialName("email") val email: String,
    @SerialName("role") val role: String,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("phone") val phone: String? = null,
    @SerialName("department") val department: String? = null,
) {
    override fun toString() = "ProfileDto(role=$role)"
}

/** All three are always sent: an empty string is how a field is cleared. */
@Serializable
internal data class UpdateProfileRequest(
    @SerialName("full_name") val fullName: String,
    @SerialName("phone") val phone: String,
    @SerialName("department") val department: String,
) {
    override fun toString() = "UpdateProfileRequest"
}

@Serializable
internal data class TenantDto(
    @SerialName("name") val name: String,
)

@Serializable
internal data class TenantStatsDto(
    @SerialName("users") val users: Int,
    @SerialName("projects") val projects: Int,
    @SerialName("tasks") val tasks: Int,
)

@Serializable
internal data class ChangePasswordRequest(
    @SerialName("current_password") val currentPassword: String,
    @SerialName("new_password") val newPassword: String,
) {
    override fun toString() = "ChangePasswordRequest"
}

/** The server ends every session on a change, so it sends this one a new token. */
@Serializable
internal data class ChangePasswordResponse(
    @SerialName("access_token") val accessToken: String? = null,
) {
    override fun toString() = "ChangePasswordResponse"
}

@Serializable
internal data class DeleteAccountRequest(
    @SerialName("password") val password: String,
) {
    override fun toString() = "DeleteAccountRequest"
}
