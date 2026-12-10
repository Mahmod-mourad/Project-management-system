package com.rafqio.projects.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.cleared
import com.rafqio.projects.core.common.withWakeHint
import com.rafqio.projects.feature.auth.domain.CredentialRules
import com.rafqio.projects.feature.auth.usecase.SignInUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * A good login changes the session, and the app's navigation follows the
 * session; this ViewModel never navigates on its own, or it would twice.
 */
@HiltViewModel
internal class LogInViewModel
    @Inject
    constructor(
        private val signIn: SignInUseCase,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(LogInUiState())
        val state: StateFlow<LogInUiState> = mutableState.asStateFlow()

        fun onEvent(event: LogInEvent) {
            when (event) {
                is LogInEvent.EmailChanged ->
                    mutableState.update {
                        it
                            .copy(
                                email = event.value,
                                emailProblem = null,
                            ).edited()
                    }
                is LogInEvent.PasswordChanged ->
                    mutableState.update { it.copy(password = event.value, passwordProblem = null).edited() }
                LogInEvent.Submit -> submit()
            }
        }

        private fun submit() {
            val form = mutableState.value
            if (form.status.isBusy) return
            val emailProblem = CredentialRules.email(form.email)
            val passwordProblem = CredentialRules.loginPassword(form.password)
            if (emailProblem != null || passwordProblem != null) {
                mutableState.update {
                    it
                        .copy(emailProblem = emailProblem, passwordProblem = passwordProblem)
                        .copy(failedChecks = it.failedChecks + 1)
                        .edited()
                }
                return
            }
            mutableState.update { it.copy(status = FormStatus.Submitting) }
            viewModelScope.launch {
                val result =
                    withWakeHint(onWaking = { mutableState.update { it.copy(status = FormStatus.Waking) } }) {
                        signIn(form.email, form.password)
                    }
                mutableState.update {
                    when (result) {
                        is Result.Success -> it.copy(password = "", status = FormStatus.Editing)
                        // The password stays: the mistake may be in the email.
                        is Result.Failure -> it.copy(status = FormStatus.Failed(result.error.logInMessage()))
                    }
                }
            }
        }

        private fun LogInUiState.edited() = copy(status = status.cleared())
    }
