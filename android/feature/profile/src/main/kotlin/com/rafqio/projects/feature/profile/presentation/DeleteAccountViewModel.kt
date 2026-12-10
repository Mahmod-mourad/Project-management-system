package com.rafqio.projects.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.cleared
import com.rafqio.projects.core.common.withWakeHint
import com.rafqio.projects.feature.profile.domain.PasswordProblem
import com.rafqio.projects.feature.profile.domain.PasswordRules
import com.rafqio.projects.feature.profile.usecase.DeleteAccountUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

internal data class DeleteAccountUiState(
    val password: String = "",
    val problem: PasswordProblem? = null,
    val status: FormStatus = FormStatus.Editing,
    val failedChecks: Int = 0,
) {
    override fun toString() = "DeleteAccountUiState(status=$status)"
}

/** Success ends the session, and the app's navigation takes it from there. */
@HiltViewModel
internal class DeleteAccountViewModel
    @Inject
    constructor(
        private val deleteAccount: DeleteAccountUseCase,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(DeleteAccountUiState())
        val state: StateFlow<DeleteAccountUiState> = mutableState.asStateFlow()

        fun onPasswordChanged(value: String) =
            mutableState.update { it.copy(password = value, problem = null, status = it.status.cleared()) }

        fun onSubmit() {
            val form = mutableState.value
            if (form.status.isBusy) return
            val problem = PasswordRules.current(form.password)
            if (problem != null) {
                mutableState.update { it.copy(problem = problem, failedChecks = it.failedChecks + 1) }
                return
            }
            mutableState.update { it.copy(status = FormStatus.Submitting) }
            viewModelScope.launch {
                val result =
                    withWakeHint(onWaking = { mutableState.update { it.copy(status = FormStatus.Waking) } }) {
                        deleteAccount(form.password)
                    }
                if (result is Result.Failure) {
                    mutableState.update { it.copy(status = FormStatus.Failed(result.error.deleteMessage())) }
                }
            }
        }
    }
