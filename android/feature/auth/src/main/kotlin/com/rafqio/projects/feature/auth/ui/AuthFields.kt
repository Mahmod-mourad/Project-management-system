package com.rafqio.projects.feature.auth.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.rafqio.projects.core.designsystem.FormTextField
import com.rafqio.projects.core.designsystem.SecretTextField
import com.rafqio.projects.feature.auth.R
import com.rafqio.projects.feature.auth.domain.FieldProblem

@Composable
internal fun EmailField(
    value: String,
    problem: FieldProblem?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit,
) = FormTextField(
    value = value,
    label = R.string.auth_email_label,
    problem = problem?.let { stringResource(it.emailText()) },
    enabled = enabled,
    onChange = onChange,
    keyboard =
        KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
        ),
    autofill = ContentType.EmailAddress,
    modifier = modifier,
)

@Composable
internal fun PasswordField(
    value: String,
    problem: FieldProblem?,
    enabled: Boolean,
    onChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) = SecretTextField(
    value = value,
    label = R.string.auth_password_label,
    problem = problem?.let { stringResource(R.string.auth_problem_password_required) },
    enabled = enabled,
    onChange = onChange,
    onDone = onDone,
    modifier = modifier,
)

@StringRes
private fun FieldProblem.emailText() =
    when (this) {
        FieldProblem.Required -> R.string.auth_problem_email_required
        FieldProblem.NotAnEmail -> R.string.auth_problem_email_shape
    }
