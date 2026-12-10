package com.rafqio.projects.core.common

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How long a submit runs before the form says the server is waking up. */
const val WAKE_HINT_AFTER_MILLIS = 5_000L

/**
 * Where a form is. Its fields are always on screen, so this is the sealed
 * part of a form's state, next to the values typed so far. A form has no
 * Empty: an empty form is just Editing. Messages are string resource ids.
 */
sealed interface FormStatus {
    data object Editing : FormStatus

    data object Submitting : FormStatus

    /** Still submitting after a few seconds: the server is most likely asleep. */
    data object Waking : FormStatus

    data class Failed(
        val message: Int,
    ) : FormStatus

    /** It worked, and the person stays on the form. */
    data class Done(
        val message: Int,
    ) : FormStatus

    val isBusy get() = this == Submitting || this == Waking
}

/** Runs [block]; if it takes long, calls [onWaking] once while it keeps going. */
suspend fun <T> withWakeHint(
    onWaking: () -> Unit,
    block: suspend () -> T,
): T =
    coroutineScope {
        val hint =
            launch {
                delay(WAKE_HINT_AFTER_MILLIS)
                onWaking()
            }
        block().also { hint.cancel() }
    }

/** An edit or a failed check makes an old answer stale; a running submit keeps its status. */
fun FormStatus.cleared(): FormStatus =
    when (this) {
        is FormStatus.Failed, is FormStatus.Done -> FormStatus.Editing
        FormStatus.Editing, FormStatus.Submitting, FormStatus.Waking -> this
    }
