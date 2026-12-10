package com.rafqio.projects.feature.profile.presentation

import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.feature.profile.domain.PasswordProblem

/** In the ViewModel only, never in saved state: it holds passwords. */
internal data class ChangePasswordUiState(
    val current: String = "",
    val new: String = "",
    val repeated: String = "",
    val currentProblem: PasswordProblem? = null,
    val newProblem: PasswordProblem? = null,
    val repeatedProblem: PasswordProblem? = null,
    val status: FormStatus = FormStatus.Editing,
    val failedChecks: Int = 0,
) {
    override fun toString() = "ChangePasswordUiState(status=$status)"
}

internal sealed interface ChangePasswordEvent {
    data class CurrentChanged(
        val value: String,
    ) : ChangePasswordEvent {
        override fun toString() = "CurrentChanged"
    }

    data class NewChanged(
        val value: String,
    ) : ChangePasswordEvent {
        override fun toString() = "NewChanged"
    }

    data class RepeatedChanged(
        val value: String,
    ) : ChangePasswordEvent {
        override fun toString() = "RepeatedChanged"
    }

    data object Submit : ChangePasswordEvent
}
