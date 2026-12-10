package com.rafqio.projects.feature.dashboard.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafqio.projects.core.common.CachedState
import com.rafqio.projects.core.designsystem.ScreenList
import com.rafqio.projects.core.designsystem.Spacing
import com.rafqio.projects.core.designsystem.cached
import com.rafqio.projects.feature.dashboard.R
import com.rafqio.projects.feature.dashboard.domain.Summary
import com.rafqio.projects.feature.dashboard.presentation.DashboardViewModel

@Composable
internal fun DashboardScreen(viewModel: DashboardViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    DashboardContent(state, viewModel::refresh)
}

@Composable
internal fun DashboardContent(
    state: CachedState<Summary>,
    onRefresh: () -> Unit,
) = ScreenList(stringResource(R.string.dashboard_title), state.refreshing && state.data != null, onRefresh) {
    cached(state, onRefresh) { summary ->
        item {
            CountsCard(
                R.string.dashboard_my_tasks,
                listOf(R.string.dashboard_open to summary.myOpen, R.string.dashboard_overdue to summary.myOverdue),
            )
        }
        item {
            CountsCard(
                R.string.dashboard_all_tasks,
                listOf(
                    R.string.dashboard_total to summary.totalTasks,
                    R.string.dashboard_open to summary.openTasks,
                    R.string.dashboard_overdue to summary.overdueTasks,
                    R.string.dashboard_completed to summary.completedTasks,
                ),
            )
        }
        item {
            CountsCard(
                R.string.dashboard_projects,
                listOf(
                    R.string.dashboard_total to summary.projects,
                    R.string.dashboard_in_progress to summary.projectsInProgress,
                    R.string.dashboard_completed to summary.projectsCompleted,
                ),
            )
        }
    }
}

@Composable
private fun CountsCard(
    @StringRes title: Int,
    counts: List<Pair<Int, Int>>,
) = Card(modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        counts.forEach { (label, count) ->
            // Read together: "Open, 3".
            Row(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(label), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(count.toString(), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
