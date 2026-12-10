package com.rafqio.projects.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester

/**
 * After a check fails, focus moves to the first field with a problem, so a
 * screen reader reads that field and its error instead of saying nothing.
 * [failedChecks] goes up on every failed check, so the same failure twice
 * still moves focus. Only a new failure moves it: the count already handled
 * is saved, so a rotation or coming back to the screen doesn't grab focus
 * and open the keyboard. The count can also drop (a new ViewModel after the
 * process died), and the next failure must still count as new.
 */
@Composable
fun FocusFirstProblem(
    failedChecks: Int,
    fields: List<Pair<Any?, FocusRequester>>,
) {
    var handled by rememberSaveable { mutableIntStateOf(failedChecks) }
    val latestFields by rememberUpdatedState(fields)
    LaunchedEffect(failedChecks) {
        if (failedChecks > handled) {
            latestFields.firstOrNull { (problem, _) -> problem != null }?.second?.requestFocus()
        }
        handled = failedChecks
    }
}
