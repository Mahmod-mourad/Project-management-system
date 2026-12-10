package com.rafqio.projects.feature.projects.presentation

import androidx.lifecycle.SavedStateHandle
import com.rafqio.projects.feature.projects.domain.ProjectDraft
import com.rafqio.projects.feature.projects.domain.ProjectPriority
import com.rafqio.projects.feature.projects.domain.ProjectStatus
import java.time.LocalDate

/**
 * What Android keeps for a screen is about 1 MB in all, and going over it
 * crashes the app. A longer description is not kept; after the app is killed
 * such a form is loaded again.
 */
private const val MAX_KEPT_TEXT = 20_000

/** A draft as plain strings, so it outlives the app being killed along with the new project's id. */
internal fun SavedStateHandle.keepDraft(
    name: String,
    draft: ProjectDraft,
) {
    if (draft.description.length > MAX_KEPT_TEXT) {
        remove<ArrayList<String?>>(name)
        return
    }
    val fields =
        listOf(
            draft.name,
            draft.description,
            draft.status?.name,
            draft.priority?.name,
            draft.startDate?.toString(),
            draft.endDate?.toString(),
        )
    // The team goes last: it is the only part with no fixed length.
    set(name, ArrayList(fields + draft.memberIds))
}

internal fun SavedStateHandle.keptDraft(name: String): ProjectDraft? {
    val kept = get<ArrayList<String?>>(name)?.iterator() ?: return null
    return ProjectDraft(
        name = kept.next().orEmpty(),
        description = kept.next().orEmpty(),
        status = kept.next()?.let(ProjectStatus::valueOf),
        priority = kept.next()?.let(ProjectPriority::valueOf),
        startDate = kept.next()?.let(LocalDate::parse),
        endDate = kept.next()?.let(LocalDate::parse),
        memberIds = kept.asSequence().filterNotNull().toSet(),
    )
}
