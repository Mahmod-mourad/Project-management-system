package com.rafqio.projects.feature.tasks.data

import com.rafqio.projects.feature.tasks.domain.Task
import com.rafqio.projects.feature.tasks.domain.TaskPriority
import com.rafqio.projects.feature.tasks.domain.TaskStatus
import java.time.LocalDate
import java.time.format.DateTimeParseException

internal fun TaskDto.toCached(
    userId: String,
    position: Int,
) = CachedTask(userId, id, position, title, status, priority, project?.name, dueDate)

internal fun TaskDto.toTask() = task(id, title, status, priority, project?.name, dueDate)

internal fun CachedTask.toTask() = task(id, title, status, priority, projectName, dueDate)

@Suppress("LongParameterList") // One place builds a Task from either source.
private fun task(
    id: String,
    title: String,
    status: String?,
    priority: String?,
    projectName: String?,
    dueDate: String?,
) = Task(id, title, statusOf(status), priorityOf(priority), projectName, dateOf(dueDate))

private fun statusOf(wire: String?) =
    when (wire) {
        "todo" -> TaskStatus.Todo
        "in_progress" -> TaskStatus.InProgress
        "in_review" -> TaskStatus.InReview
        "completed" -> TaskStatus.Completed
        "cancelled" -> TaskStatus.Cancelled
        else -> TaskStatus.Unknown
    }

private fun priorityOf(wire: String?) =
    when (wire) {
        "low" -> TaskPriority.Low
        "medium" -> TaskPriority.Medium
        "high" -> TaskPriority.High
        "urgent" -> TaskPriority.Urgent
        else -> TaskPriority.Unknown
    }

/** A date this app can't read is left off the card, not a reason to lose the list. */
private fun dateOf(wire: String?): LocalDate? =
    wire?.let {
        try {
            LocalDate.parse(it)
        } catch (_: DateTimeParseException) {
            null
        }
    }
