package com.rafqio.projects.core.designsystem

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** A date with no time, picked from a calendar, and a way to take it off again. */
@Composable
fun DateField(
    @StringRes label: Int,
    value: LocalDate?,
    enabled: Boolean,
    onChange: (LocalDate?) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val shown =
        value?.let { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(it) }
            ?: stringResource(R.string.design_no_date)
    Row(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { picking = true }, enabled = enabled, modifier = Modifier.weight(1f)) {
            Text(stringResource(label, shown))
        }
        if (value != null) {
            TextButton(onClick = { onChange(null) }, enabled = enabled) {
                Text(stringResource(R.string.design_clear_date))
            }
        }
    }
    if (picking) {
        Calendar(value, onDismiss = { picking = false }) {
            picking = false
            onChange(it)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Calendar(
    start: LocalDate?,
    onDismiss: () -> Unit,
    onPick: (LocalDate) -> Unit,
) {
    // The picker counts in UTC midnights, whatever the phone's zone.
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis = start?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis == null) {
                        onDismiss()
                    } else {
                        onPick(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
            ) { Text(stringResource(R.string.design_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.design_cancel)) } },
    ) {
        DatePicker(state = state)
    }
}
