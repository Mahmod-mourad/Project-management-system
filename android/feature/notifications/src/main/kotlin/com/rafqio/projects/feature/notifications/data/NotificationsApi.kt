package com.rafqio.projects.feature.notifications.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

internal interface NotificationsApi {
    @GET("notifications")
    suspend fun notifications(
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
    ): List<NotificationDto>

    @PATCH("notifications/{id}/read")
    suspend fun markRead(
        @Path("id") id: String,
    )

    @POST("notifications/mark-all-read")
    suspend fun markAllRead()
}

@Serializable
internal data class NotificationDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("message") val message: String,
    @SerialName("read") val read: Boolean = false,
    /** Free-form JSON the database triggers write. */
    @SerialName("data") val data: JsonElement? = null,
    @SerialName("created_at") val createdAt: String? = null,
)
