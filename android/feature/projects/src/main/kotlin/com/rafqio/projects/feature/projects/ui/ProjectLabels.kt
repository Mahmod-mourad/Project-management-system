package com.rafqio.projects.feature.projects.ui

import androidx.annotation.StringRes
import com.rafqio.projects.feature.projects.R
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
