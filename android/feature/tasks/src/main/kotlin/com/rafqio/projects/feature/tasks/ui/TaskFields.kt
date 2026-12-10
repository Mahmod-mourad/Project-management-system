package com.rafqio.projects.feature.tasks.ui

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import com.rafqio.projects.core.designsystem.Choice
import com.rafqio.projects.core.designsystem.ChoiceField
import com.rafqio.projects.core.designsystem.DateField
import com.rafqio.projects.core.designsystem.FocusFirstProblem
import com.rafqio.projects.core.designsystem.FormTextField
import com.rafqio.projects.feature.tasks.R
import com.rafqio.projects.feature.tasks.domain.Named
import com.rafqio.projects.feature.tasks.domain.TaskDraft
import com.rafqio.projects.feature.tasks.domain.TaskPriority
import com.rafqio.projects.feature.tasks.domain.TaskStatus
import com.rafqio.projects.feature.tasks.presentation.TaskFormUiState

private const val DESCRIPTION_MIN_LINES = 3
private const val DESCRIPTION_MAX_LINES = 8

@Composable
internal fun TaskFields(
    state: TaskFormUiState,
    draft: TaskDraft,
    onEdit: ((TaskDraft) -> TaskDraft) -> Unit,
) {
    val editable = !state.status.isBusy
    val title = remember { FocusRequester() }
    FocusFirstProblem(state.failedChecks, listOf(state.titleProblem to title))
    FormTextField(
        value = draft.title,
        label = R.string.tasks_field_title,
        problem = state.titleProblem?.let { stringResource(it) },
        enabled = editable,
        onChange = { text -> onEdit { it.copy(title = text) } },
        modifier = Modifier.focusRequester(title),
    )
    FormTextField(
        value = draft.description,
        label = R.string.tasks_field_description,
        problem = null,
        enabled = editable,
        onChange = { text -> onEdit { it.copy(description = text) } },
        lines = TextFieldLineLimits.MultiLine(DESCRIPTION_MIN_LINES, DESCRIPTION_MAX_LINES),
        // Enter makes a new line here instead of jumping to the next field.
        keyboard = KeyboardOptions(imeAction = ImeAction.Default),
    )
    TaskChoices(state, draft, editable, onEdit)
    DateField(R.string.tasks_field_due, draft.dueDate, editable) { date -> onEdit { it.copy(dueDate = date) } }
}

@Composable
private fun TaskChoices(
    state: TaskFormUiState,
    draft: TaskDraft,
    editable: Boolean,
    onEdit: ((TaskDraft) -> TaskDraft) -> Unit,
) {
    val statuses =
        TaskStatus.entries.mapNotNull { status ->
            status.label()?.let { Choice(status, stringResource(it)) }
        }
    ChoiceField(R.string.tasks_field_status, statuses, draft.status, editable) { status ->
        onEdit { it.copy(status = status) }
    }
    val priorities =
        TaskPriority.entries.mapNotNull { priority -> priority.label()?.let { Choice(priority, stringResource(it)) } }
    ChoiceField(R.string.tasks_field_priority, priorities, draft.priority, editable) { priority ->
        onEdit { it.copy(priority = priority) }
    }
    ChoiceField(
        R.string.tasks_field_project,
        optional(state.projects, stringResource(R.string.tasks_no_project)),
        draft.projectId,
        editable,
    ) { id -> onEdit { it.copy(projectId = id) } }
    ChoiceField(
        R.string.tasks_field_assignee,
        optional(state.people, stringResource(R.string.tasks_nobody)),
        draft.assigneeId,
        editable,
    ) { id -> onEdit { it.copy(assigneeId = id) } }
}

private fun optional(
    values: List<Named>,
    none: String,
): List<Choice<String?>> = listOf(Choice<String?>(null, none)) + values.map { Choice<String?>(it.id, it.name) }
