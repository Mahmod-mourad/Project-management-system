package com.rafqio.projects.feature.tasks.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.rafqio.projects.core.designsystem.SecondaryButton
import com.rafqio.projects.core.designsystem.Spacing
import com.rafqio.projects.feature.tasks.R
import com.rafqio.projects.feature.tasks.presentation.TasksContent

/** Everything the list can be when it has no tasks to show. */
@Composable
internal fun Placeholder(
    content: TasksContent,
    onRetry: () -> Unit,
) = Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(Spacing.md),
) {
    when (content) {
        TasksContent.Loading -> {
            val loading = stringResource(R.string.tasks_loading)
            CircularProgressIndicator(Modifier.semantics { contentDescription = loading })
        }
        TasksContent.Empty -> Text(stringResource(R.string.tasks_empty))
        TasksContent.NothingFound -> Text(stringResource(R.string.tasks_nothing_found))
        is TasksContent.Failed -> {
            Text(stringResource(content.message))
            SecondaryButton(onClick = onRetry) { Text(stringResource(R.string.tasks_retry)) }
        }
        // The list draws these itself.
        is TasksContent.Tasks -> Unit
    }
}

@Composable
internal fun LoadMore(
    loading: Boolean,
    error: Int?,
    onClick: () -> Unit,
) = Column {
    error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
    SecondaryButton(onClick = onClick, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(if (loading) R.string.tasks_loading else R.string.tasks_load_more))
    }
}
