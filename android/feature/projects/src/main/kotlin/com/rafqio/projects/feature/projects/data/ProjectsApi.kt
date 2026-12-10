package com.rafqio.projects.feature.projects.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

internal interface ProjectsApi {
    @GET("projects")
    suspend fun projects(
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
        @Query("q") text: String? = null,
    ): List<ProjectDto>

    @GET("projects/{id}")
    suspend fun project(
        @Path("id") id: String,
    ): ProjectDetailDto

    @GET("projects/{id}/stats")
    suspend fun stats(
        @Path("id") id: String,
    ): ProjectStatsDto
}

@Serializable
internal data class ProjectDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("status") val status: String? = null,
    /** The server sends the task count as a one-item list. */
    @SerialName("tasks") val tasks: List<CountDto> = emptyList(),
    @SerialName("team_members") val team: List<MemberDto> = emptyList(),
)

@Serializable
internal data class CountDto(
    @SerialName("count") val count: Int,
)

@Serializable
internal data class MemberDto(
    @SerialName("user") val user: PersonDto? = null,
)

@Serializable
internal data class PersonDto(
    @SerialName("full_name") val fullName: String? = null,
)

@Serializable
internal data class ProjectDetailDto(
    @SerialName("name") val name: String,
    @SerialName("description") val description: String? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("tasks") val tasks: List<ProjectTaskDto> = emptyList(),
    @SerialName("team_members") val team: List<MemberDto> = emptyList(),
)

@Serializable
internal data class ProjectTaskDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("status") val status: String? = null,
)

@Serializable
internal data class ProjectStatsDto(
    @SerialName("totalTasks") val totalTasks: Int,
    @SerialName("completedTasks") val completedTasks: Int,
    @SerialName("completionRate") val completionRate: Int,
)
