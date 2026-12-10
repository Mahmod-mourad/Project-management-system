package com.rafqio.projects.feature.auth.presentation

import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.feature.auth.domain.FieldProblem

/**
 * The login form. It lives in the ViewModel only, never in saved state: a
 * saved-state Bundle can be written to disk, and this holds a password.
 */
internal data class LogInUiState(
    val email: String = "",
    val password: String = "",
    val emailProblem: FieldProblem? = null,
    val passwordProblem: FieldProblem? = null,
    val status: FormStatus = FormStatus.Editing,
    /** Goes up each time Submit finds a problem, so the screen can move focus to it. */
    val failedChecks: Int = 0,
) {
    override fun toString() = "LogInUiState(status=$status)"
}

internal sealed interface LogInEvent {
    data class EmailChanged(
        val value: String,
    ) : LogInEvent {
        override fun toString() = "EmailChanged"
    }

    data class PasswordChanged(
        val value: String,
    ) : LogInEvent {
        override fun toString() = "PasswordChanged"
    }

    data object Submit : LogInEvent
}
