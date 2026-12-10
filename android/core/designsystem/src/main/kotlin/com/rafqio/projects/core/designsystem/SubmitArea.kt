package com.rafqio.projects.core.designsystem

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.rafqio.projects.core.common.FormStatus

/**
 * The submit button and the status line under it. The line is always there,
 * empty when there's nothing to say: a screen reader announces a live region
 * whose text changes, not always one that just appeared. [destructive] is for
 * an action that can't be undone.
 */
@Composable
fun SubmitArea(
    status: FormStatus,
    @StringRes label: Int,
    destructive: Boolean = false,
    onSubmit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onSubmit,
        enabled = !status.isBusy,
        colors =
            if (destructive) {
                ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError)
            } else {
                ButtonDefaults.buttonColors()
            },
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (status.isBusy) BusyLabel() else Text(stringResource(label))
    }
    val note =
        when (status) {
            FormStatus.Waking -> R.string.design_waking
            is FormStatus.Failed -> status.message
            is FormStatus.Done -> status.message
            FormStatus.Editing, FormStatus.Submitting -> null
        }
    Text(
        text = note?.let { stringResource(it) }.orEmpty(),
        color = if (status is FormStatus.Failed) colors.error else colors.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun BusyLabel() =
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(IconSize.sm),
            strokeWidth = ProgressIndicatorDefaults.CircularStrokeWidth / 2,
        )
        Text(stringResource(R.string.design_submitting))
    }
