package com.rafqio.projects.feature.tasks.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

internal interface TasksApi {
    @GET("tasks")
    suspend fun tasks(
        @Query("assignee_id") assigneeId: String,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
        @Query("q") text: String? = null,
    ): List<TaskDto>
}

/** Enums stay strings here, so a value this version doesn't know still parses. */
@Serializable
internal data class TaskDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("status") val status: String? = null,
    @SerialName("priority") val priority: String? = null,
    @SerialName("project") val project: ProjectRefDto? = null,
    @SerialName("due_date") val dueDate: String? = null,
)

@Serializable
internal data class ProjectRefDto(
    @SerialName("name") val name: String,
)
