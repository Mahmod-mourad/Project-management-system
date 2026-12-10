package com.rafqio.projects.feature.tasks.domain

import java.time.LocalDate

/** [Unknown] is a status or priority a newer server added: the task still shows. */
internal enum class TaskStatus { Todo, InProgress, InReview, Completed, Cancelled, Unknown }

internal enum class TaskPriority { Low, Medium, High, Urgent, Unknown }

internal data class Task(
    val id: String,
    val title: String,
    val status: TaskStatus,
    val priority: TaskPriority,
    val projectName: String?,
    val dueDate: LocalDate?,
)
