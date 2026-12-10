package com.rafqio.projects.feature.dashboard.domain

/** Counted by the server, "overdue" included: the phone's clock has no say. */
internal data class Summary(
    val myOpen: Int,
    val myOverdue: Int,
    val openTasks: Int,
    val overdueTasks: Int,
    val completedTasks: Int,
    val totalTasks: Int,
    val projects: Int,
    val projectsInProgress: Int,
    val projectsCompleted: Int,
)
