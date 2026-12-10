package com.rafqio.projects.feature.projects.ui

import androidx.annotation.StringRes
import com.rafqio.projects.feature.projects.R
import com.rafqio.projects.feature.projects.domain.ProjectPriority
import com.rafqio.projects.feature.projects.domain.ProjectStatus

@StringRes
internal fun ProjectStatus.label(): Int =
    when (this) {
        ProjectStatus.Planning -> R.string.projects_status_planning
        ProjectStatus.InProgress -> R.string.projects_status_in_progress
        ProjectStatus.OnHold -> R.string.projects_status_on_hold
        ProjectStatus.Completed -> R.string.projects_status_completed
        ProjectStatus.Cancelled -> R.string.projects_status_cancelled
        ProjectStatus.Unknown -> R.string.projects_status_unknown
    }

@StringRes
internal fun ProjectPriority.label(): Int =
    when (this) {
        ProjectPriority.Low -> R.string.projects_priority_low
        ProjectPriority.Medium -> R.string.projects_priority_medium
        ProjectPriority.High -> R.string.projects_priority_high
        ProjectPriority.Urgent -> R.string.projects_priority_urgent
    }
