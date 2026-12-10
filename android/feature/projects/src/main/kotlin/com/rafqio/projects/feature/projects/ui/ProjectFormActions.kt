package com.rafqio.projects.feature.projects.ui

import com.rafqio.projects.feature.projects.domain.ProjectDraft

internal class ProjectFormActions(
    val onEdit: ((ProjectDraft) -> ProjectDraft) -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onBack: () -> Unit = {},
)
