package com.rafqio.projects.feature.auth.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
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
import com.rafqio.projects.core.designsystem.IconSize
import com.rafqio.projects.core.designsystem.Spacing
import com.rafqio.projects.feature.auth.R
import com.rafqio.projects.feature.auth.presentation.FormStatus

/**
 * The submit button and the status line under it. The line is always there,
 * empty when there's nothing to say: a screen reader announces a live region
 * whose text changes, not always one that just appeared.
 */
@Composable
internal fun SubmitArea(
    status: FormStatus,
    @StringRes label: Int,
    onSubmit: () -> Unit,
) {
    Button(onClick = onSubmit, enabled = !status.isBusy, modifier = Modifier.fillMaxWidth()) {
        if (status.isBusy) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(IconSize.sm),
                    strokeWidth = ProgressIndicatorDefaults.CircularStrokeWidth / 2,
                )
                Text(stringResource(R.string.auth_submitting))
            }
        } else {
            Text(stringResource(label))
        }
    }
    val note =
        when (status) {
            FormStatus.Waking -> R.string.auth_waking
            is FormStatus.Failed -> status.message
            FormStatus.Editing, FormStatus.Submitting -> null
        }
    val colors = MaterialTheme.colorScheme
    Text(
        text = note?.let { stringResource(it) }.orEmpty(),
        color = if (status is FormStatus.Failed) colors.error else colors.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
