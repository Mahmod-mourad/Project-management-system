package com.rafqio.projects.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.cleared
import com.rafqio.projects.core.common.withWakeHint
import com.rafqio.projects.feature.profile.R
import com.rafqio.projects.feature.profile.domain.PasswordRules
import com.rafqio.projects.feature.profile.usecase.ChangePasswordUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
internal class ChangePasswordViewModel
    @Inject
    constructor(
        private val changePassword: ChangePasswordUseCase,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(ChangePasswordUiState())
        val state: StateFlow<ChangePasswordUiState> = mutableState.asStateFlow()

        fun onEvent(event: ChangePasswordEvent) {
            when (event) {
                is ChangePasswordEvent.CurrentChanged ->
                    edit { it.copy(current = event.value, currentProblem = null) }
                is ChangePasswordEvent.NewChanged -> edit { it.copy(new = event.value, newProblem = null) }
                is ChangePasswordEvent.RepeatedChanged ->
                    edit { it.copy(repeated = event.value, repeatedProblem = null) }
                ChangePasswordEvent.Submit -> submit()
            }
        }

        private fun edit(change: (ChangePasswordUiState) -> ChangePasswordUiState) =
            mutableState.update { change(it).copy(status = it.status.cleared()) }

        private fun submit() {
            val form = mutableState.value
            if (form.status.isBusy || !passes(form)) return
            mutableState.update { it.copy(status = FormStatus.Submitting) }
            viewModelScope.launch {
                val result =
                    withWakeHint(onWaking = { mutableState.update { it.copy(status = FormStatus.Waking) } }) {
                        changePassword(form.current, form.new)
                    }
                mutableState.update {
                    when (result) {
                        // The passwords leave memory as soon as they've done their job.
                        is Result.Success ->
                            ChangePasswordUiState(
                                status = FormStatus.Done(R.string.profile_password_changed),
                                failedChecks = it.failedChecks,
                            )
                        is Result.Failure -> it.copy(status = FormStatus.Failed(result.error.changePasswordMessage()))
                    }
                }
            }
        }

        private fun passes(form: ChangePasswordUiState): Boolean {
            val current = PasswordRules.current(form.current)
            val new = PasswordRules.new(form.new)
            val repeated = PasswordRules.repeated(form.repeated, form.new)
            if (current == null && new == null && repeated == null) return true
            edit {
                it.copy(
                    currentProblem = current,
                    newProblem = new,
                    repeatedProblem = repeated,
                    failedChecks = it.failedChecks + 1,
                )
            }
            return false
        }
    }
