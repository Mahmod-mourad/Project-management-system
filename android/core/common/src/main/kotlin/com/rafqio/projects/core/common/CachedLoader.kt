package com.rafqio.projects.core.common

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * A screen's view of something that has a saved copy: show [data] when there
 * is one, and [error] says why it may be old, or why there is nothing.
 */
data class CachedState<out T>(
    val data: T? = null,
    val refreshing: Boolean = true,
    val error: AppError? = null,
)

/** Follows the saved copy and refreshes it, for a ViewModel to expose. */
class CachedLoader<T>(
    private val scope: CoroutineScope,
    saved: Flow<T?>,
    private val fetch: suspend () -> Result<Unit, AppError>,
) {
    private val mutableState = MutableStateFlow(CachedState<T>())
    val state: StateFlow<CachedState<T>> = mutableState.asStateFlow()
    private var running = false

    init {
        scope.launch { saved.collect { data -> mutableState.update { it.copy(data = data) } } }
        refresh()
    }

    /** Something newer arrived another way, so the last failure no longer describes the data. */
    fun clearError() = mutableState.update { it.copy(error = null) }

    fun refresh() {
        if (running) return
        running = true
        mutableState.update { it.copy(refreshing = true) }
        scope.launch {
            val result = fetch()
            running = false
            mutableState.update { it.copy(refreshing = false, error = (result as? Result.Failure)?.error) }
        }
    }
}
