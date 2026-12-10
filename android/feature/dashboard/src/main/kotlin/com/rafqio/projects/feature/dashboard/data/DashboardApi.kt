package com.rafqio.projects.feature.dashboard.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET

internal interface DashboardApi {
    @GET("dashboard/summary")
    suspend fun summary(): SummaryDto
}

@Serializable
internal data class SummaryDto(
    @SerialName("projects") val projects: ProjectCountsDto,
    @SerialName("tasks") val tasks: TaskCountsDto,
    @SerialName("myTasks") val myTasks: MyTaskCountsDto,
)

@Serializable
internal data class ProjectCountsDto(
    @SerialName("total") val total: Int,
    @SerialName("inProgress") val inProgress: Int,
    @SerialName("completed") val completed: Int,
)

@Serializable
internal data class TaskCountsDto(
    @SerialName("total") val total: Int,
    @SerialName("open") val open: Int,
    @SerialName("completed") val completed: Int,
    @SerialName("overdue") val overdue: Int,
)

@Serializable
internal data class MyTaskCountsDto(
    @SerialName("open") val open: Int,
    @SerialName("overdue") val overdue: Int,
)
