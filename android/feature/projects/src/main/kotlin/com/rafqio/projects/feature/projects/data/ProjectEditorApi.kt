package com.rafqio.projects.feature.projects.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

internal interface ProjectEditorApi {
    @GET("projects/{id}")
    suspend fun project(
        @Path("id") id: String,
    ): EditableProjectDto

    @POST("projects")
    suspend fun create(
        @Body project: JsonObject,
    ): SavedProjectDto

    @PATCH("projects/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Body changes: JsonObject,
    ): SavedProjectDto

    @GET("users")
    suspend fun people(): List<UserDto>
}

@Serializable
internal data class EditableProjectDto(
    @SerialName("name") val name: String,
    @SerialName("description") val description: String? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("priority") val priority: String? = null,
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("team_members") val team: List<TeamEntryDto> = emptyList(),
)

@Serializable
internal data class TeamEntryDto(
    @SerialName("user") val user: TeamUserDto? = null,
)

@Serializable
internal data class TeamUserDto(
    @SerialName("id") val id: String? = null,
)

@Serializable
internal data class UserDto(
    @SerialName("id") val id: String,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("email") val email: String? = null,
)

@Serializable
internal data class SavedProjectDto(
    @SerialName("id") val id: String,
)
