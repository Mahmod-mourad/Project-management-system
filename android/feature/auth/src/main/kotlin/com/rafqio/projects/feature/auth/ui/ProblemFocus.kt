package com.rafqio.projects.feature.auth.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import com.rafqio.projects.feature.auth.domain.FieldProblem

/**
 * After a check fails, focus moves to the first field with a problem, so a
 * screen reader reads that field and its error instead of saying nothing.
 * [failedChecks] goes up on every failed check, so the same failure twice
 * still moves focus. Only a new failure moves it: the count already handled
 * is saved, so a rotation or coming back to the screen doesn't grab focus
 * and open the keyboard.
 */
@Composable
internal fun FocusFirstProblem(
    failedChecks: Int,
    fields: List<Pair<FieldProblem?, FocusRequester>>,
) {
    var handled by rememberSaveable { mutableIntStateOf(failedChecks) }
    val latestFields by rememberUpdatedState(fields)
    LaunchedEffect(failedChecks) {
        if (failedChecks > handled) {
            handled = failedChecks
            latestFields.firstOrNull { (problem, _) -> problem != null }?.second?.requestFocus()
        }
    }
}
