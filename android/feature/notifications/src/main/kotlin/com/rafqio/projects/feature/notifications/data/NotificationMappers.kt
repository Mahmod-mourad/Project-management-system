package com.rafqio.projects.feature.notifications.data

import com.rafqio.projects.feature.notifications.domain.Notification
import com.rafqio.projects.feature.notifications.domain.NotificationTarget
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

internal fun NotificationDto.toNotification() =
    Notification(
        id = id,
        title = title,
        message = message,
        read = read,
        sentAt = instantOf(createdAt),
        target = targetOf(data),
    )

private fun targetOf(data: JsonElement?): NotificationTarget? {
    val fields = data as? JsonObject ?: return null
    return fields.id("task_id")?.let(NotificationTarget::Task)
        ?: fields.id("project_id")?.let(NotificationTarget::Project)
}

private fun JsonObject.id(name: String): String? =
    (get(name) as? JsonPrimitive)?.takeIf { it.isString }?.content?.ifBlank { null }

/** A time this app can't read is left off the card, not a reason to lose the list. */
private fun instantOf(wire: String?): Instant? =
    wire?.let {
        try {
            OffsetDateTime.parse(it).toInstant()
        } catch (_: DateTimeParseException) {
            null
        }
    }
