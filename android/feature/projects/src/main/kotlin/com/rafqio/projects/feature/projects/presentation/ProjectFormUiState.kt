package com.rafqio.projects.feature.projects.presentation

import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.feature.projects.domain.Person
import com.rafqio.projects.feature.projects.domain.ProjectDraft

internal data class ProjectFormUiState(
    val isNew: Boolean,
    /** Null until the form has been loaded; fields are only drawn after that. */
    val draft: ProjectDraft? = null,
    val loadError: Int? = null,
    val people: List<Person> = emptyList(),
    val nameProblem: Int? = null,
    val datesProblem: Int? = null,
    val failedChecks: Int = 0,
    val status: FormStatus = FormStatus.Editing,
)
