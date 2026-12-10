package com.rafqio.projects.feature.tasks.presentation

import androidx.lifecycle.SavedStateHandle
import com.rafqio.projects.feature.tasks.domain.TaskDraft
import com.rafqio.projects.feature.tasks.domain.TaskPriority
import com.rafqio.projects.feature.tasks.domain.TaskStatus
import java.time.LocalDate

/**
 * What Android keeps for a screen is about 1 MB in all, and going over it
 * crashes the app. A longer description is not kept; after the app is killed
 * such a form is loaded again.
 */
private const val MAX_KEPT_TEXT = 20_000

/** A draft as plain strings, so it outlives the app being killed along with the new task's id. */
internal fun SavedStateHandle.keepDraft(
    name: String,
    draft: TaskDraft,
) {
    if (draft.description.length > MAX_KEPT_TEXT) {
        remove<ArrayList<String?>>(name)
        return
    }
    set(
        name,
        arrayListOf(
            draft.title,
            draft.description,
            draft.status?.name,
            draft.priority?.name,
            draft.projectId,
            draft.assigneeId,
            draft.dueDate?.toString(),
        ),
    )
}

internal fun SavedStateHandle.keptDraft(name: String): TaskDraft? {
    val kept = get<ArrayList<String?>>(name)?.iterator() ?: return null
    return TaskDraft(
        title = kept.next().orEmpty(),
        description = kept.next().orEmpty(),
        status = kept.next()?.let(TaskStatus::valueOf),
        priority = kept.next()?.let(TaskPriority::valueOf),
        projectId = kept.next(),
        assigneeId = kept.next(),
        dueDate = kept.next()?.let(LocalDate::parse),
    )
}
