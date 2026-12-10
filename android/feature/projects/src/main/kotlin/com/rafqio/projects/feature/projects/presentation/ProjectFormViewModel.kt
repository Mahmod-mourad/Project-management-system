package com.rafqio.projects.feature.projects.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.cleared
import com.rafqio.projects.core.common.withWakeHint
import com.rafqio.projects.feature.projects.R
import com.rafqio.projects.feature.projects.domain.MAX_NAME_LENGTH
import com.rafqio.projects.feature.projects.domain.ProjectDraft
import com.rafqio.projects.feature.projects.usecase.OpenProjectFormUseCase
import com.rafqio.projects.feature.projects.usecase.SaveProjectUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

private const val NEW_ID = "newProjectId"
private const val TYPED = "typed"
private const val STARTED_FROM = "startedFrom"

@HiltViewModel
internal class ProjectFormViewModel
    @Inject
    constructor(
        private val arguments: SavedStateHandle,
        private val openForm: OpenProjectFormUseCase,
        private val saveProject: SaveProjectUseCase,
    ) : ViewModel() {
        private val existing: String? = arguments[PROJECT_ID_ARGUMENT]

        // A new project gets its id once, so every retry of this form is the same one to the server.
        private val projectId: String =
            existing ?: arguments[NEW_ID] ?: UUID.randomUUID().toString().also { arguments[NEW_ID] = it }

        private val mutableState = MutableStateFlow(ProjectFormUiState(isNew = existing == null))
        val state: StateFlow<ProjectFormUiState> = mutableState.asStateFlow()

        private val savedChannel = Channel<Unit>(Channel.CONFLATED)

        /** One event: the project was saved and the form is finished with. */
        val saved = savedChannel.receiveAsFlow()

        init {
            load()
        }

        fun load() {
            mutableState.update { it.copy(loadError = null) }
            viewModelScope.launch {
                val result = openForm(existing)
                mutableState.update {
                    when (result) {
                        is Result.Success ->
                            it.copy(draft = restored(result.value.draft), people = result.value.people)
                        is Result.Failure -> it.copy(loadError = result.error.formMessage())
                    }
                }
            }
        }

        private var startedFrom: ProjectDraft? = null

        /** What was typed before the app was killed wins over what the server has now. */
        private fun restored(loaded: ProjectDraft): ProjectDraft {
            startedFrom = arguments.keptDraft(STARTED_FROM)
                ?: loaded.also { arguments.keepDraft(STARTED_FROM, it) }
            return arguments.keptDraft(TYPED) ?: loaded
        }

        fun edit(change: (ProjectDraft) -> ProjectDraft) {
            mutableState.update {
                val before = it.draft
                val draft = before?.let(change)
                val sameName = draft?.name == before?.name
                val sameDates = draft?.startDate == before?.startDate && draft?.endDate == before?.endDate
                it.copy(
                    draft = draft,
                    nameProblem = it.nameProblem.takeIf { _ -> sameName },
                    datesProblem = it.datesProblem.takeIf { _ -> sameDates },
                    status = it.status.cleared(),
                )
            }
            mutableState.value.draft?.let { arguments.keepDraft(TYPED, it) }
        }

        fun submit() {
            val form = mutableState.value
            val draft = form.draft ?: return
            if (form.status.isBusy || !passes(draft)) return
            mutableState.update { it.copy(status = FormStatus.Submitting) }
            viewModelScope.launch {
                val before = startedFrom.takeUnless { form.isNew }
                val result =
                    withWakeHint(onWaking = { mutableState.update { it.copy(status = FormStatus.Waking) } }) {
                        saveProject(projectId, draft, before)
                    }
                when (result) {
                    // Stays busy: the screen is on its way out.
                    is Result.Success -> savedChannel.send(Unit)
                    is Result.Failure ->
                        mutableState.update { it.copy(status = FormStatus.Failed(result.error.formMessage())) }
                }
            }
        }

        private fun passes(draft: ProjectDraft): Boolean {
            val name =
                when {
                    draft.name.isBlank() -> R.string.projects_problem_name_required
                    draft.name.trim().length > MAX_NAME_LENGTH -> R.string.projects_problem_name_long
                    else -> null
                }
            val start = draft.startDate
            val end = draft.endDate
            val backwards = start != null && end != null && end.isBefore(start)
            if (name == null && !backwards) return true
            mutableState.update {
                it.copy(
                    nameProblem = name,
                    datesProblem = R.string.projects_problem_dates.takeIf { backwards },
                    failedChecks = it.failedChecks + 1,
                )
            }
            return false
        }
    }
