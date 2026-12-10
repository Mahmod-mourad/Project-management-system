package com.rafqio.projects.feature.projects.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.rafqio.projects.core.designsystem.Choice
import com.rafqio.projects.core.designsystem.ChoiceField
import com.rafqio.projects.core.designsystem.DateField
import com.rafqio.projects.core.designsystem.FocusFirstProblem
import com.rafqio.projects.core.designsystem.FormTextField
import com.rafqio.projects.core.designsystem.Spacing
import com.rafqio.projects.feature.projects.R
import com.rafqio.projects.feature.projects.domain.Person
import com.rafqio.projects.feature.projects.domain.ProjectDraft
import com.rafqio.projects.feature.projects.domain.ProjectPriority
import com.rafqio.projects.feature.projects.domain.ProjectStatus
import com.rafqio.projects.feature.projects.presentation.ProjectFormUiState

private const val DESCRIPTION_MIN_LINES = 3
private const val DESCRIPTION_MAX_LINES = 8

@Composable
internal fun ProjectFields(
    state: ProjectFormUiState,
    draft: ProjectDraft,
    onEdit: ((ProjectDraft) -> ProjectDraft) -> Unit,
) {
    val editable = !state.status.isBusy
    val name = remember { FocusRequester() }
    val dates = remember { FocusRequester() }
    FocusFirstProblem(state.failedChecks, listOf(state.nameProblem to name, state.datesProblem to dates))
    FormTextField(
        value = draft.name,
        label = R.string.projects_field_name,
        problem = state.nameProblem?.let { stringResource(it) },
        enabled = editable,
        onChange = { text -> onEdit { it.copy(name = text) } },
        modifier = Modifier.focusRequester(name),
    )
    FormTextField(
        value = draft.description,
        label = R.string.projects_field_description,
        problem = null,
        enabled = editable,
        onChange = { text -> onEdit { it.copy(description = text) } },
        lines = TextFieldLineLimits.MultiLine(DESCRIPTION_MIN_LINES, DESCRIPTION_MAX_LINES),
        keyboard = KeyboardOptions(imeAction = ImeAction.Default),
    )
    Choices(draft, editable, onEdit)
    Dates(draft, editable, state.datesProblem, dates, onEdit)
    Team(state.people, draft.memberIds, editable, onEdit)
}

@Composable
private fun Choices(
    draft: ProjectDraft,
    editable: Boolean,
    onEdit: ((ProjectDraft) -> ProjectDraft) -> Unit,
) {
    val statuses =
        ProjectStatus.entries
            .filter { it != ProjectStatus.Unknown }
            .map { Choice<ProjectStatus?>(it, stringResource(it.label())) }
    ChoiceField(R.string.projects_field_status, statuses, draft.status, editable) { status ->
        onEdit { it.copy(status = status) }
    }
    val priorities = ProjectPriority.entries.map { Choice<ProjectPriority?>(it, stringResource(it.label())) }
    ChoiceField(R.string.projects_field_priority, priorities, draft.priority, editable) { priority ->
        onEdit { it.copy(priority = priority) }
    }
}

@Composable
private fun Dates(
    draft: ProjectDraft,
    editable: Boolean,
    problem: Int?,
    focus: FocusRequester,
    onEdit: ((ProjectDraft) -> ProjectDraft) -> Unit,
) {
    DateField(R.string.projects_field_start, draft.startDate, editable) { date ->
        onEdit { it.copy(startDate = date) }
    }
    DateField(R.string.projects_field_end, draft.endDate, editable) { date -> onEdit { it.copy(endDate = date) } }
    // Focusable, so a failed save scrolls up to it and a screen reader reads it.
    problem?.let {
        Text(
            text = stringResource(it),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.focusRequester(focus).focusable(),
        )
    }
}

@Composable
private fun Team(
    people: List<Person>,
    chosen: Set<String>,
    editable: Boolean,
    onEdit: ((ProjectDraft) -> ProjectDraft) -> Unit,
) {
    Text(
        text = stringResource(R.string.projects_team),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    people.forEach { person ->
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Spacing.xxl)
                    .toggleable(value = person.id in chosen, enabled = editable, role = Role.Checkbox) { on ->
                        onEdit { it.copy(memberIds = if (on) it.memberIds + person.id else it.memberIds - person.id) }
                    },
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = person.id in chosen, onCheckedChange = null, enabled = editable)
            Text(person.name)
        }
    }
}
