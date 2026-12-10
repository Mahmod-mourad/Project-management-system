package com.rafqio.projects.core.designsystem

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

/** One line of text. [problem], when set, marks the field and is read with it. */
@Composable
fun FormTextField(
    value: String,
    @StringRes label: Int,
    problem: String?,
    enabled: Boolean,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboard: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    autofill: ContentType? = null,
    lines: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
) {
    val field = rememberFieldFollowing(value, onChange)
    OutlinedTextField(
        state = field,
        label = { Text(stringResource(label)) },
        isError = problem != null,
        supportingText = problem?.let { { Text(it) } },
        enabled = enabled,
        lineLimits = lines,
        keyboardOptions = keyboard,
        modifier = modifier.fillMaxWidth().semantics { if (autofill != null) contentType = autofill },
    )
}

/** A password: hidden, never saved to the instance Bundle. [onDone] makes it the last field. */
@Composable
fun SecretTextField(
    value: String,
    @StringRes label: Int,
    problem: String?,
    enabled: Boolean,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
    autofill: ContentType = ContentType.Password,
) {
    val field = rememberFieldFollowing(value, onChange)
    OutlinedSecureTextField(
        state = field,
        label = { Text(stringResource(label)) },
        isError = problem != null,
        supportingText = problem?.let { { Text(it) } },
        enabled = enabled,
        keyboardOptions =
            KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done,
            ),
        onKeyboardAction = { performDefault -> onDone?.invoke() ?: performDefault() },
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
 * starting text isn't echoed back. The field follows the ViewModel one way,
 * with one exception: a value the ViewModel emptied (a password after it was
 * used) empties the field too, without reporting that as the person's edit.
 */
@Composable
private fun rememberFieldFollowing(
    value: String,
    onChange: (String) -> Unit,
): TextFieldState {
    val field = remember { TextFieldState(value) }
    val latestOnChange by rememberUpdatedState(onChange)
    val known = remember { LastKnown(value) }
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.collect { text ->
            if (text != known.text) {
                known.text = text
                latestOnChange(text)
            }
        }
    }
    LaunchedEffect(value) {
        // Emptied by the ViewModel: the field last reported something else.
        if (value.isEmpty() && known.text.isNotEmpty()) {
            known.text = ""
            field.edit { replace(0, length, "") }
        }
    }
    return field
}

/** The field's text as the ViewModel last heard it. */
private class LastKnown(
    var text: String,
)
