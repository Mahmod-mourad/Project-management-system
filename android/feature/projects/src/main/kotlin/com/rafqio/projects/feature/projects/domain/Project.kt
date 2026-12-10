package com.rafqio.projects.feature.projects.domain

import java.time.LocalDate

/** [Unknown] is a value a newer server added: the project still shows. */
internal enum class ProjectStatus { Planning, InProgress, OnHold, Completed, Cancelled, Unknown }

internal data class ProjectSummary(
    val id: String,
    val name: String,
    val status: ProjectStatus,
    val tasks: Int,
    val members: Int,
)

internal data class ProjectList(
    val projects: List<ProjectSummary>,
    val hasMore: Boolean,
)

internal data class ProjectTask(
    val id: String,
    val title: String,
    val done: Boolean,
)

internal data class ProjectDetail(
    val name: String,
    val description: String?,
    val status: ProjectStatus,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val completedTasks: Int,
    val totalTasks: Int,
    /** Worked out by the server. */
    val completionPercent: Int,
    val team: List<String>,
    val tasks: List<ProjectTask>,
)
