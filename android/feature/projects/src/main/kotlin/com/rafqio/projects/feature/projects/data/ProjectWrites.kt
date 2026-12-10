package com.rafqio.projects.feature.projects.data

import com.rafqio.projects.feature.projects.domain.ProjectDraft
import com.rafqio.projects.feature.projects.domain.ProjectPriority
import com.rafqio.projects.feature.projects.domain.ProjectStatus
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal fun EditableProjectDto.toDraft() =
    ProjectDraft(
        name = name,
        description = description.orEmpty(),
        status = ProjectStatus.entries.firstOrNull { it.wire() != null && it.wire() == status },
        priority = ProjectPriority.entries.firstOrNull { it.wire() == priority },
        startDate = dateOf(startDate),
        endDate = dateOf(endDate),
        memberIds = team.mapNotNull { it.user?.id }.toSet(),
    )

/**
 * A new project and the id this form gave it. Empty fields are sent too: a
 * retry updates the first attempt, and must be able to clear what it set.
 */
internal fun newProject(
    id: String,
    draft: ProjectDraft,
): JsonObject = JsonObject(draft.fields() + ("id" to JsonPrimitive(id)))

/** The fields that differ. A null is sent as null, which clears it on the server. */
internal fun changes(
    before: ProjectDraft,
    after: ProjectDraft,
): JsonObject {
    val old = before.fields()
    return JsonObject(after.fields().filter { (name, value) -> old[name] != value })
}

private fun ProjectDraft.fields(): Map<String, JsonElement> =
    mapOf(
        "name" to JsonPrimitive(name),
        "description" to JsonPrimitive(description.ifEmpty { null }),
        "status" to JsonPrimitive(status?.wire()),
        "priority" to JsonPrimitive(priority?.wire()),
        "start_date" to JsonPrimitive(startDate?.toString()),
        "end_date" to JsonPrimitive(endDate?.toString()),
        // Sorted, so the same people in another order is not a change.
        "team_member_ids" to JsonArray(memberIds.sorted().map(::JsonPrimitive)),
    )

private fun ProjectStatus.wire() =
    when (this) {
        ProjectStatus.Planning -> "planning"
        ProjectStatus.InProgress -> "in_progress"
        ProjectStatus.OnHold -> "on_hold"
        ProjectStatus.Completed -> "completed"
        ProjectStatus.Cancelled -> "cancelled"
        ProjectStatus.Unknown -> null
    }

private fun ProjectPriority.wire() =
    when (this) {
        ProjectPriority.Low -> "low"
        ProjectPriority.Medium -> "medium"
        ProjectPriority.High -> "high"
        ProjectPriority.Urgent -> "urgent"
    }
