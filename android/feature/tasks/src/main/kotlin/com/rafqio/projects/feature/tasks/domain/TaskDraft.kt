package com.rafqio.projects.feature.tasks.domain

import java.time.LocalDate

/** The server's column holds this many characters. */
internal const val MAX_TITLE_LENGTH = 255

/**
 * A task as the form edits it. [status] or [priority] is null when the server
 * has a value this version doesn't know: it is then left as it is.
 */
internal data class TaskDraft(
    val title: String = "",
    val description: String = "",
    val status: TaskStatus? = TaskStatus.Todo,
    val priority: TaskPriority? = TaskPriority.Medium,
    val projectId: String? = null,
    val assigneeId: String? = null,
    val dueDate: LocalDate? = null,
)

/** Something a task can point at: a project or a person. */
internal data class Named(
    val id: String,
    val name: String,
)

internal data class TaskForm(
    val draft: TaskDraft,
    val projects: List<Named>,
    val people: List<Named>,
)
