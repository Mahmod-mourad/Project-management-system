package com.rafqio.projects.feature.auth.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.rafqio.projects.feature.auth.R
import com.rafqio.projects.feature.auth.domain.FieldProblem

@Composable
internal fun EmailField(
    value: String,
    problem: FieldProblem?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit,
) = AuthTextField(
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
) {
    val field = rememberFieldFollowing(value, onChange)
    OutlinedSecureTextField(
        state = field,
        label = { Text(stringResource(R.string.auth_password_label)) },
        isError = problem != null,
        supportingText = problem?.let { { Text(stringResource(R.string.auth_problem_password_required)) } },
        enabled = enabled,
        keyboardOptions =
            KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
        onKeyboardAction = { onDone() },
        modifier = modifier.fillMaxWidth().semantics { contentType = ContentType.Password },
    )
}

@StringRes
private fun FieldProblem.emailText() =
    when (this) {
        FieldProblem.Required -> R.string.auth_problem_email_required
        FieldProblem.NotAnEmail -> R.string.auth_problem_email_shape
    }

@Composable
private fun AuthTextField(
    value: String,
    @StringRes label: Int,
    problem: String?,
    enabled: Boolean,
    onChange: (String) -> Unit,
    keyboard: KeyboardOptions,
    autofill: ContentType,
    modifier: Modifier,
) {
    val field = rememberFieldFollowing(value, onChange)
    OutlinedTextField(
        state = field,
        label = { Text(stringResource(label)) },
        isError = problem != null,
        supportingText = problem?.let { { Text(it) } },
        enabled = enabled,
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = keyboard,
        modifier = modifier.fillMaxWidth().semantics { contentType = autofill },
    )
}

/**
 * The field's own text, starting from the ViewModel's value and reporting
 * every edit back. Plain remember, not rememberTextFieldState: that one is
 * saved in the instance Bundle, which can reach disk, and a password must
 * not. The ViewModel keeps the text across rotation; the field starts from it.
 *
 * Only text that differs from the last value reported is sent, so the
 * starting text isn't echoed back. The field follows the ViewModel one way:
 * if the ViewModel ever changed a value on its own (it clears the password
 * only after a login, when this screen is already gone), the field wouldn't
 * show it.
 */
@Composable
private fun rememberFieldFollowing(
    value: String,
    onChange: (String) -> Unit,
): TextFieldState {
    val field = remember { TextFieldState(value) }
    val latestOnChange by rememberUpdatedState(onChange)
    LaunchedEffect(field) {
        var known = value
        snapshotFlow { field.text.toString() }.collect { text ->
            if (text != known) {
                known = text
                latestOnChange(text)
            }
        }
    }
    return field
}
