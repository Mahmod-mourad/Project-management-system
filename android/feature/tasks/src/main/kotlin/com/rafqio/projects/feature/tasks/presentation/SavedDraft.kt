package com.rafqio.projects.feature.tasks.presentation

import androidx.lifecycle.SavedStateHandle
import com.rafqio.projects.feature.tasks.domain.TaskDraft
import com.rafqio.projects.feature.tasks.domain.TaskPriority
import com.rafqio.projects.feature.tasks.domain.TaskStatus
import java.time.LocalDate

/** A draft as plain strings, so it outlives the app being killed along with the new task's id. */
internal fun SavedStateHandle.keepDraft(
    name: String,
    draft: TaskDraft,
) {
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
