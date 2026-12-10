package com.rafqio.projects.feature.tasks.ui

import com.rafqio.projects.feature.tasks.domain.TaskDraft

internal class TaskFormActions(
    val onEdit: ((TaskDraft) -> TaskDraft) -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onBack: () -> Unit = {},
)
