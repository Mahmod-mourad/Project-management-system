package com.rafqio.projects.feature.projects.data

import com.rafqio.projects.feature.projects.domain.ProjectDetail
import com.rafqio.projects.feature.projects.domain.ProjectList
import com.rafqio.projects.feature.projects.domain.ProjectStatus
import com.rafqio.projects.feature.projects.domain.ProjectSummary
import com.rafqio.projects.feature.projects.domain.ProjectTask
import java.time.LocalDate
import java.time.format.DateTimeParseException

internal fun ProjectDto.toSummary() =
    ProjectSummary(id, name, statusOf(status), tasks.firstOrNull()?.count ?: 0, team.size)

internal fun SavedList.toList() = ProjectList(projects.map { it.toSummary() }, hasMore)

internal fun SavedDetail.toDetail() =
    ProjectDetail(
        name = project.name,
        description = project.description?.takeIf { it.isNotBlank() },
        status = statusOf(project.status),
        startDate = dateOf(project.startDate),
        endDate = dateOf(project.endDate),
        completedTasks = stats.completedTasks,
        totalTasks = stats.totalTasks,
        completionPercent = stats.completionRate,
        team = project.team.mapNotNull { it.user?.fullName },
        tasks = project.tasks.map { ProjectTask(it.id, it.title, done = it.status == "completed") },
    )

private fun statusOf(wire: String?) =
    when (wire) {
        "planning" -> ProjectStatus.Planning
        "in_progress" -> ProjectStatus.InProgress
        "on_hold" -> ProjectStatus.OnHold
        "completed" -> ProjectStatus.Completed
        "cancelled" -> ProjectStatus.Cancelled
        else -> ProjectStatus.Unknown
    }

internal fun dateOf(wire: String?): LocalDate? =
    wire?.let {
        try {
            LocalDate.parse(it)
        } catch (_: DateTimeParseException) {
            null
        }
    }
