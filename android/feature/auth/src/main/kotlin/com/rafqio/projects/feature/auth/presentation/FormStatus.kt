package com.rafqio.projects.feature.auth.presentation

import androidx.annotation.StringRes
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How long a submit runs before the form says the server is waking up. */
internal const val AUTH_WAKE_HINT_AFTER_MILLIS = 5_000L

/**
 * Where a form is. Its fields are always on screen, so this is the sealed
 * part of a form's state, next to the values typed so far. A form has no
 * Empty: an empty form is just Editing.
 */
internal sealed interface FormStatus {
    data object Editing : FormStatus

    data object Submitting : FormStatus

    /** Still submitting after a few seconds: the server is most likely asleep. */
    data object Waking : FormStatus

    data class Failed(
        @param:StringRes val message: Int,
    ) : FormStatus

    val isBusy get() = this == Submitting || this == Waking
}

/** Runs [block]; if it takes long, calls [onWaking] once while it keeps going. */
internal suspend fun <T> withWakeHint(
    onWaking: () -> Unit,
    block: suspend () -> T,
): T =
    coroutineScope {
        val hint =
            launch {
                delay(AUTH_WAKE_HINT_AFTER_MILLIS)
                onWaking()
            }
        block().also { hint.cancel() }
    }

/** An edit or a failed check makes an old server message stale; a running submit keeps its status. */
internal fun FormStatus.cleared(): FormStatus = if (this is FormStatus.Failed) FormStatus.Editing else this
