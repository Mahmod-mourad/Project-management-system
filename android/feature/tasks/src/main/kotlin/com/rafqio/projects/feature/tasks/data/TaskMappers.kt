package com.rafqio.projects.feature.tasks.data

import com.rafqio.projects.feature.tasks.domain.Task
import com.rafqio.projects.feature.tasks.domain.TaskDraft
import com.rafqio.projects.feature.tasks.domain.TaskPriority
import com.rafqio.projects.feature.tasks.domain.TaskStatus
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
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

internal fun TaskDetailDto.toDraft() =
    TaskDraft(
        title = title,
        description = description.orEmpty(),
        status = statusOf(status).takeUnless { it == TaskStatus.Unknown },
        priority = priorityOf(priority).takeUnless { it == TaskPriority.Unknown },
        projectId = projectId,
        assigneeId = assigneeId,
        dueDate = dateOf(dueDate),
    )

internal fun TaskDraft.toBody(id: String) =
    TaskBody(
        title = title,
        description = description.ifEmpty { null },
        projectId = projectId,
        assigneeId = assigneeId,
        dueDate = dueDate?.toString(),
        status = status?.wire(),
        priority = priority?.wire(),
        id = id,
    )

/** The fields that differ. A null is sent as null, which clears it on the server. */
internal fun changes(
    before: TaskDraft,
    after: TaskDraft,
): JsonObject {
    val old = before.fields()
    return JsonObject(after.fields().filter { (name, value) -> old[name] != value })
}

private fun TaskDraft.fields(): Map<String, JsonElement> =
    mapOf(
        "title" to JsonPrimitive(title),
        "description" to JsonPrimitive(description.ifEmpty { null }),
        "status" to JsonPrimitive(status?.wire()),
        "priority" to JsonPrimitive(priority?.wire()),
        "project_id" to JsonPrimitive(projectId),
        "assignee_id" to JsonPrimitive(assigneeId),
        "due_date" to JsonPrimitive(dueDate?.toString()),
    )

private fun TaskStatus.wire() =
    when (this) {
        TaskStatus.Todo -> "todo"
        TaskStatus.InProgress -> "in_progress"
        TaskStatus.InReview -> "in_review"
        TaskStatus.Completed -> "completed"
        TaskStatus.Cancelled -> "cancelled"
        TaskStatus.Unknown -> null
    }

private fun TaskPriority.wire() =
    when (this) {
        TaskPriority.Low -> "low"
        TaskPriority.Medium -> "medium"
        TaskPriority.High -> "high"
        TaskPriority.Urgent -> "urgent"
        TaskPriority.Unknown -> null
    }
