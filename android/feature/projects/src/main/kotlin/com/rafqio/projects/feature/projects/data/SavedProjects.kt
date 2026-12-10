package com.rafqio.projects.feature.projects.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** What is kept on the phone: the server's rows, as they came. */
@Serializable
internal data class SavedList(
    @SerialName("projects") val projects: List<ProjectDto>,
    @SerialName("hasMore") val hasMore: Boolean,
)

@Serializable
internal data class SavedDetail(
    @SerialName("project") val project: ProjectDetailDto,
    @SerialName("stats") val stats: ProjectStatsDto,
)

/** Null for a copy an older version of the app saved; the next refresh replaces it. */
internal inline fun <reified T> decodeSaved(body: String): T? =
    try {
        Json.decodeFromString<T>(body)
    } catch (_: SerializationException) {
        null
    }
