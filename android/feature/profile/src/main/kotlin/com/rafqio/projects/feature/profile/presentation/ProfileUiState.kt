package com.rafqio.projects.feature.profile.presentation

import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.feature.profile.domain.Organisation

internal data class ProfileUiState(
    val content: ProfileContent = ProfileContent.Loading,
    val signingOut: Boolean = false,
)

internal sealed interface ProfileContent {
    data object Loading : ProfileContent

    data class Failed(
        val message: Int,
    ) : ProfileContent

    data class Ready(
        val email: String,
        val role: String,
        val organisation: Organisation?,
        val fullName: String,
        val phone: String,
        val department: String,
        val nameMissing: Boolean = false,
        val failedChecks: Int = 0,
        val status: FormStatus = FormStatus.Editing,
    ) : ProfileContent {
        override fun toString() = "Ready(role=$role, status=$status)"
    }
}

internal sealed interface ProfileEvent {
    data class NameChanged(
        val value: String,
    ) : ProfileEvent {
        override fun toString() = "NameChanged"
    }

    data class PhoneChanged(
        val value: String,
    ) : ProfileEvent {
        override fun toString() = "PhoneChanged"
    }

    data class DepartmentChanged(
        val value: String,
    ) : ProfileEvent {
        override fun toString() = "DepartmentChanged"
    }

    data object Save : ProfileEvent

    data object Retry : ProfileEvent

    data object SignOut : ProfileEvent
}
