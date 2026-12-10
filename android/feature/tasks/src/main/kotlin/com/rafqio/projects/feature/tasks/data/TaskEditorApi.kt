package com.rafqio.projects.feature.tasks.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

internal interface TaskEditorApi {
    @GET("tasks/{id}")
    suspend fun task(
        @Path("id") id: String,
    ): TaskDetailDto

    @POST("tasks")
    suspend fun create(
        @Body task: TaskBody,
    ): SavedTaskDto

    @PATCH("tasks/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Body changes: JsonObject,
    ): SavedTaskDto

    @GET("projects")
    suspend fun projects(
        @Query("limit") limit: Int,
    ): List<ProjectNameDto>

    @GET("users")
    suspend fun people(): List<PersonNameDto>
}

@Serializable
internal data class TaskDetailDto(
    @SerialName("title") val title: String,
    @SerialName("description") val description: String? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("priority") val priority: String? = null,
    @SerialName("project_id") val projectId: String? = null,
    @SerialName("assignee_id") val assigneeId: String? = null,
    @SerialName("due_date") val dueDate: String? = null,
)

/**
 * A new task. A field without a default is always sent; one with a default is
 * left out when null, so the server applies its own.
 */
@Serializable
internal data class TaskBody(
    @SerialName("title") val title: String,
    @SerialName("description") val description: String?,
    @SerialName("project_id") val projectId: String?,
    @SerialName("assignee_id") val assigneeId: String?,
    @SerialName("due_date") val dueDate: String?,
    @SerialName("status") val status: String? = null,
    @SerialName("priority") val priority: String? = null,
    @SerialName("id") val id: String? = null,
)

@Serializable
internal data class SavedTaskDto(
    @SerialName("id") val id: String,
)

@Serializable
internal data class ProjectNameDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
)

@Serializable
internal data class PersonNameDto(
    @SerialName("id") val id: String,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("email") val email: String? = null,
)
