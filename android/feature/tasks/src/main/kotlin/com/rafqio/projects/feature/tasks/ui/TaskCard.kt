package com.rafqio.projects.feature.tasks.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.rafqio.projects.core.designsystem.Spacing
import com.rafqio.projects.feature.tasks.R
import com.rafqio.projects.feature.tasks.domain.Task
import com.rafqio.projects.feature.tasks.domain.TaskPriority
import com.rafqio.projects.feature.tasks.domain.TaskStatus
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun TaskCard(task: Task) =
    // Read as one item: title, project, status, date.
    Card(modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Column(modifier = Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(task.title, style = MaterialTheme.typography.titleMedium)
            task.projectName?.let { Muted(it) }
            val labels = listOfNotNull(task.status.label(), task.priority.label())
            if (labels.isNotEmpty()) Muted(labels.map { stringResource(it) }.joinToString(" · "))
            task.dueDate?.let {
                val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(it)
                Muted(stringResource(R.string.tasks_due, date))
            }
        }
    }

@Composable
private fun Muted(text: String) =
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

@StringRes
private fun TaskStatus.label(): Int? =
    when (this) {
        TaskStatus.Todo -> R.string.tasks_status_todo
        TaskStatus.InProgress -> R.string.tasks_status_in_progress
        TaskStatus.InReview -> R.string.tasks_status_in_review
        TaskStatus.Completed -> R.string.tasks_status_completed
        TaskStatus.Cancelled -> R.string.tasks_status_cancelled
        TaskStatus.Unknown -> null
    }

@StringRes
private fun TaskPriority.label(): Int? =
    when (this) {
        TaskPriority.Low -> R.string.tasks_priority_low
        TaskPriority.Medium -> R.string.tasks_priority_medium
        TaskPriority.High -> R.string.tasks_priority_high
        TaskPriority.Urgent -> R.string.tasks_priority_urgent
        TaskPriority.Unknown -> null
    }
