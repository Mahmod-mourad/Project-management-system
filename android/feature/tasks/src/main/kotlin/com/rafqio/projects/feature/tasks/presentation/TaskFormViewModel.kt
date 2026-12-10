package com.rafqio.projects.feature.tasks.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.cleared
import com.rafqio.projects.core.common.withWakeHint
import com.rafqio.projects.feature.tasks.R
import com.rafqio.projects.feature.tasks.domain.MAX_TITLE_LENGTH
import com.rafqio.projects.feature.tasks.domain.TaskDraft
import com.rafqio.projects.feature.tasks.usecase.OpenTaskFormUseCase
import com.rafqio.projects.feature.tasks.usecase.SaveTaskUseCase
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

/** The name the route's property is saved under. */
internal const val TASK_ID_ARGUMENT = "taskId"
private const val NEW_ID = "newTaskId"
private const val TYPED = "typed"
private const val STARTED_FROM = "startedFrom"

@HiltViewModel
internal class TaskFormViewModel
    @Inject
    constructor(
        private val arguments: SavedStateHandle,
        private val openForm: OpenTaskFormUseCase,
        private val saveTask: SaveTaskUseCase,
    ) : ViewModel() {
        private val existing: String? = arguments[TASK_ID_ARGUMENT]

        // A new task gets its id once, and keeps it if the app is killed: every
        // retry of this form is then the same task to the server.
        private val taskId: String =
            existing ?: arguments[NEW_ID] ?: UUID.randomUUID().toString().also { arguments[NEW_ID] = it }

        private val mutableState = MutableStateFlow(TaskFormUiState(isNew = existing == null))
        val state: StateFlow<TaskFormUiState> = mutableState.asStateFlow()

        private val savedChannel = Channel<Unit>(Channel.CONFLATED)

        /** One event: the task was saved and the form is finished with. */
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
                            it.copy(
                                draft = restored(result.value.draft),
                                projects = result.value.projects,
                                people = result.value.people,
                            )
                        is Result.Failure -> it.copy(loadError = result.error.tasksMessage())
                    }
                }
            }
        }

        /** What was typed before the app was killed wins over what the server has now. */
        private fun restored(loaded: TaskDraft): TaskDraft {
            if (arguments.keptDraft(STARTED_FROM) == null) arguments.keepDraft(STARTED_FROM, loaded)
            return arguments.keptDraft(TYPED) ?: loaded
        }

        fun edit(change: (TaskDraft) -> TaskDraft) {
            mutableState.update {
                val draft = it.draft?.let(change)
                val problem = it.titleProblem.takeIf { _ -> draft?.title == it.draft?.title }
                it.copy(draft = draft, titleProblem = problem, status = it.status.cleared())
            }
            mutableState.value.draft?.let { arguments.keepDraft(TYPED, it) }
        }

        fun submit() {
            val form = mutableState.value
            val draft = form.draft ?: return
            if (form.status.isBusy || !passes(draft)) return
            mutableState.update { it.copy(status = FormStatus.Submitting) }
            viewModelScope.launch {
                val result =
                    withWakeHint(onWaking = { mutableState.update { it.copy(status = FormStatus.Waking) } }) {
                        saveTask(
                            taskId,
                            draft,
                            startedFrom = arguments.keptDraft(STARTED_FROM).takeUnless { form.isNew },
                        )
                    }
                when (result) {
                    // Stays busy: the screen is on its way out.
                    is Result.Success -> savedChannel.send(Unit)
                    is Result.Failure ->
                        mutableState.update { it.copy(status = FormStatus.Failed(result.error.saveMessage())) }
                }
            }
        }

        private fun passes(draft: TaskDraft): Boolean {
            val problem =
                when {
                    draft.title.isBlank() -> R.string.tasks_problem_title_required
                    draft.title.trim().length > MAX_TITLE_LENGTH -> R.string.tasks_problem_title_long
                    else -> return true
                }
            mutableState.update { it.copy(titleProblem = problem, failedChecks = it.failedChecks + 1) }
            return false
        }

        private fun AppError.saveMessage(): Int =
            when (this) {
                is AppError.Validation, is AppError.Conflict -> R.string.tasks_error_refused
                AppError.NotFound -> R.string.tasks_error_gone
                else -> tasksMessage()
            }
    }
