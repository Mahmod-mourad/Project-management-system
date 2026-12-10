package com.rafqio.projects.feature.startup.data

import com.rafqio.projects.core.network.Unauthenticated
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.POST

internal interface StartupApi {
    @Unauthenticated
    @GET("app-config")
    suspend fun appConfig(): AppConfigDto

    @POST("auth/refresh")
    suspend fun refresh(): RefreshDto
}

@Serializable
internal data class AppConfigDto(
    @SerialName("android") val android: AndroidConfigDto,
)

@Serializable
internal data class AndroidConfigDto(
    @SerialName("minSupportedVersionCode") val minSupportedVersionCode: Long,
)

@Serializable
internal data class RefreshDto(
    @SerialName("access_token") val accessToken: String,
) {
    override fun toString() = "RefreshDto"
}
