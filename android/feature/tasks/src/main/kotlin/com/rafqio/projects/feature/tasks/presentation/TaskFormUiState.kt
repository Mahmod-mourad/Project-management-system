package com.rafqio.projects.feature.tasks.presentation

import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.feature.tasks.domain.Named
import com.rafqio.projects.feature.tasks.domain.TaskDraft

internal data class TaskFormUiState(
    val isNew: Boolean,
    /** Null until the form has been loaded; fields are only drawn after that. */
    val draft: TaskDraft? = null,
    val loadError: Int? = null,
    val projects: List<Named> = emptyList(),
    val people: List<Named> = emptyList(),
    val titleProblem: Int? = null,
    val failedChecks: Int = 0,
    val status: FormStatus = FormStatus.Editing,
)
