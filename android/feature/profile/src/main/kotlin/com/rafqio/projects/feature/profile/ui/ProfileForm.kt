package com.rafqio.projects.feature.profile.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.rafqio.projects.core.designsystem.FocusFirstProblem
import com.rafqio.projects.core.designsystem.FormTextField
import com.rafqio.projects.core.designsystem.Spacing
import com.rafqio.projects.core.designsystem.SubmitArea
import com.rafqio.projects.feature.profile.R
import com.rafqio.projects.feature.profile.domain.Organisation
import com.rafqio.projects.feature.profile.presentation.ProfileContent
import com.rafqio.projects.feature.profile.presentation.ProfileEvent

@Composable
internal fun ProfileForm(
    form: ProfileContent.Ready,
    onEvent: (ProfileEvent) -> Unit,
) {
    val editable = !form.status.isBusy
    val nameFocus = remember { FocusRequester() }
    FocusFirstProblem(form.failedChecks, listOf((if (form.nameMissing) true else null) to nameFocus))
    // Email and role are the administrator's to change, so they are text, not fields.
    ReadOnly(R.string.profile_email_label, form.email)
    ReadOnly(R.string.profile_role_label, roleName(form.role))
    FormTextField(
        value = form.fullName,
        label = R.string.profile_name_label,
        problem = if (form.nameMissing) stringResource(R.string.profile_problem_name_required) else null,
        enabled = editable,
        onChange = { onEvent(ProfileEvent.NameChanged(it)) },
        modifier = Modifier.focusRequester(nameFocus),
        autofill = ContentType.PersonFullName,
    )
    FormTextField(
        value = form.phone,
        label = R.string.profile_phone_label,
        problem = null,
        enabled = editable,
        onChange = { onEvent(ProfileEvent.PhoneChanged(it)) },
        keyboard = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
        autofill = ContentType.PhoneNumber,
    )
    FormTextField(
        value = form.department,
        label = R.string.profile_department_label,
        problem = null,
        enabled = editable,
        onChange = { onEvent(ProfileEvent.DepartmentChanged(it)) },
        keyboard = KeyboardOptions(imeAction = ImeAction.Done),
    )
    SubmitArea(form.status, R.string.profile_save) { onEvent(ProfileEvent.Save) }
}

@Composable
internal fun OrganisationCard(organisation: Organisation?) =
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            Text(
                text = organisation?.name ?: stringResource(R.string.profile_organisation_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            if (organisation == null) {
                Text(stringResource(R.string.profile_organisation_unavailable))
            } else {
                Text(stringResource(R.string.profile_organisation_members, organisation.members))
                Text(stringResource(R.string.profile_organisation_projects, organisation.projects))
                Text(stringResource(R.string.profile_organisation_tasks, organisation.tasks))
            }
        }
    }

@Composable
private fun ReadOnly(
    @StringRes label: Int,
    value: String,
) = Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(text = value, style = MaterialTheme.typography.bodyLarge)
}

/** A role this version doesn't know is shown as the server wrote it. */
@Composable
private fun roleName(role: String): String =
    when (role) {
        "admin" -> stringResource(R.string.profile_role_admin)
        "manager" -> stringResource(R.string.profile_role_manager)
        "member" -> stringResource(R.string.profile_role_member)
        else -> role
    }
