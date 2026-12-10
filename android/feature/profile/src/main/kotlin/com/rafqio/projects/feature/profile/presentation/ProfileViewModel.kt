package com.rafqio.projects.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.cleared
import com.rafqio.projects.core.common.withWakeHint
import com.rafqio.projects.feature.profile.R
import com.rafqio.projects.feature.profile.domain.Profile
import com.rafqio.projects.feature.profile.domain.ProfileEdit
import com.rafqio.projects.feature.profile.usecase.LoadProfileUseCase
import com.rafqio.projects.feature.profile.usecase.ProfileOverview
import com.rafqio.projects.feature.profile.usecase.SignOutUseCase
import com.rafqio.projects.feature.profile.usecase.UpdateProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
internal class ProfileViewModel
    @Inject
    constructor(
        private val load: LoadProfileUseCase,
        private val updateProfile: UpdateProfileUseCase,
        private val signOut: SignOutUseCase,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(ProfileUiState())
        val state: StateFlow<ProfileUiState> = mutableState.asStateFlow()

        init {
            loadProfile()
        }

        fun onEvent(event: ProfileEvent) {
            when (event) {
                is ProfileEvent.NameChanged -> edit { it.copy(fullName = event.value, nameMissing = false) }
                is ProfileEvent.PhoneChanged -> edit { it.copy(phone = event.value) }
                is ProfileEvent.DepartmentChanged -> edit { it.copy(department = event.value) }
                ProfileEvent.Save -> save()
                ProfileEvent.Retry -> loadProfile()
                ProfileEvent.SignOut -> leave()
            }
        }

        private fun loadProfile() {
            show(ProfileContent.Loading)
            viewModelScope.launch {
                when (val result = load()) {
                    is Result.Success -> show(result.value.toReady())
                    is Result.Failure -> show(ProfileContent.Failed(result.error.profileMessage()))
                }
            }
        }

        private fun save() {
            val form = mutableState.value.content as? ProfileContent.Ready
            if (form == null || form.status.isBusy) return
            if (form.fullName.isBlank()) {
                edit { it.copy(nameMissing = true, failedChecks = it.failedChecks + 1) }
                return
            }
            ready { it.copy(status = FormStatus.Submitting) }
            viewModelScope.launch {
                val result =
                    withWakeHint(onWaking = { ready { it.copy(status = FormStatus.Waking) } }) {
                        updateProfile(ProfileEdit(form.fullName, form.phone, form.department))
                    }
                ready {
                    when (result) {
                        is Result.Success -> it.saved(result.value)
                        is Result.Failure -> it.copy(status = FormStatus.Failed(result.error.profileMessage()))
                    }
                }
            }
        }

        private fun leave() {
            if (mutableState.value.signingOut) return
            mutableState.update { it.copy(signingOut = true) }
            viewModelScope.launch { signOut() }
        }

        private fun show(content: ProfileContent) = mutableState.update { it.copy(content = content) }

        private fun ready(change: (ProfileContent.Ready) -> ProfileContent.Ready) =
            mutableState.update { state ->
                val form = state.content as? ProfileContent.Ready ?: return@update state
                state.copy(content = change(form))
            }

        private fun edit(change: (ProfileContent.Ready) -> ProfileContent.Ready) =
            ready { change(it).copy(status = it.status.cleared()) }

        private fun ProfileOverview.toReady() =
            ProfileContent.Ready(
                email = profile.email,
                role = profile.role,
                organisation = organisation,
                fullName = profile.fullName,
                phone = profile.phone,
                department = profile.department,
            )

        private fun ProfileContent.Ready.saved(profile: Profile) =
            copy(
                fullName = profile.fullName,
                phone = profile.phone,
                department = profile.department,
                status = FormStatus.Done(R.string.profile_saved),
            )
    }
