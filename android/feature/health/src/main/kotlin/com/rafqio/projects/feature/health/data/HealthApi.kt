package com.rafqio.projects.feature.health.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET

internal interface HealthApi {
    /** Public on the server: no token needed. */
    @GET("health")
    suspend fun check(): HealthDto
}

@Serializable
internal data class HealthDto(
    @SerialName("status") val status: String,
)
