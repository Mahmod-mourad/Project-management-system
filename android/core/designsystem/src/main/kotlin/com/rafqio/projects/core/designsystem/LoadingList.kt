package com.rafqio.projects.core.designsystem

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.rafqio.projects.core.common.CachedState

/**
 * A screen that is one scrolling list with pull to refresh. The title scrolls
 * with the rows, so a phone held sideways still has room for them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenList(
    title: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onBack: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) = Scaffold { padding ->
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize().padding(padding),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            if (onBack != null) {
                item { TextButton(onClick = onBack) { Text(stringResource(R.string.design_back)) } }
            }
            item {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() },
                )
            }
            content()
        }
    }
}

/**
 * The rows for a [CachedState]: the saved data, with a note when it may be old,
 * or a spinner, or the reason there is nothing and a way to try again.
 */
fun <T> LazyListScope.cached(
    state: CachedState<T>,
    onRetry: () -> Unit,
    rows: LazyListScope.(T) -> Unit,
) {
    val data = state.data
    val error = state.error
    when {
        data != null -> {
            if (error != null) item { OldDataNote(error.loadMessage()) }
            rows(data)
        }
        error != null && !state.refreshing -> item { LoadFailed(error.loadMessage(), onRetry) }
        else -> item { Spinner() }
    }
}

@Composable
fun OldDataNote(
    @StringRes reason: Int,
) = Text(
    text = stringResource(R.string.design_showing_saved, stringResource(reason)),
    color = MaterialTheme.colorScheme.error,
    style = MaterialTheme.typography.bodyMedium,
)

@Composable
fun LoadFailed(
    @StringRes message: Int,
    onRetry: () -> Unit,
) = Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(Spacing.md),
) {
    Text(stringResource(message))
    OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.design_retry)) }
}

@Composable
fun Spinner() =
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        val loading = stringResource(R.string.design_loading)
        CircularProgressIndicator(Modifier.semantics { contentDescription = loading })
    }
