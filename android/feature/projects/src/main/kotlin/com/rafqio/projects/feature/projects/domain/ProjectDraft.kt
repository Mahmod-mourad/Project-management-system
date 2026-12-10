package com.rafqio.projects.feature.projects.domain

import java.time.LocalDate

/** The server's column holds this many characters. */
internal const val MAX_NAME_LENGTH = 255

internal enum class ProjectPriority { Low, Medium, High, Urgent }

/**
 * A project as the form edits it. [status] or [priority] is null when the
 * server has a value this version doesn't know: it is then left as it is.
 */
internal data class ProjectDraft(
    val name: String = "",
    val description: String = "",
    val status: ProjectStatus? = ProjectStatus.Planning,
    val priority: ProjectPriority? = ProjectPriority.Medium,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val memberIds: Set<String> = emptySet(),
)

internal data class Person(
    val id: String,
    val name: String,
)

internal data class ProjectForm(
    val draft: ProjectDraft,
    val people: List<Person>,
)
