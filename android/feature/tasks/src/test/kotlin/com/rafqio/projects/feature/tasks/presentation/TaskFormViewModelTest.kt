package com.rafqio.projects.feature.tasks.presentation

import androidx.lifecycle.SavedStateHandle
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.feature.tasks.FakeTaskEditor
import com.rafqio.projects.feature.tasks.R
import com.rafqio.projects.feature.tasks.signedIn
import com.rafqio.projects.feature.tasks.usecase.OpenTaskFormUseCase
import com.rafqio.projects.feature.tasks.usecase.SaveTaskUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TaskFormViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val editor = FakeTaskEditor()
    private val arguments = SavedStateHandle()

    private fun form(handle: SavedStateHandle = arguments) =
        TaskFormViewModel(handle, OpenTaskFormUseCase(editor, signedIn()), SaveTaskUseCase(editor))

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a new task starts assigned to whoever writes it`() =
        runTest(dispatcher) {
            val form = form()
            advanceUntilIdle()

            assertEquals(
                "me",
                form.state.value.draft
                    ?.assigneeId,
            )
        }

    @Test
    fun `a double tap sends one task`() =
        runTest(dispatcher) {
            val form = form()
            advanceUntilIdle()
            form.edit { it.copy(title = "  Call the client ") }

            form.submit()
            form.submit()
            advanceUntilIdle()

            assertEquals(
                "Call the client",
                editor.created
                    .single()
                    .second.title,
            )
            assertEquals(Unit, form.saved.first())
        }

    @Test
    fun `a retry, even after the app was killed, is the same task to the server`() =
        runTest(dispatcher) {
            editor.saveFailure = AppError.Timeout
            val first = form()
            advanceUntilIdle()
            first.edit { it.copy(title = "Call") }
            first.submit()
            advanceUntilIdle()
            assertEquals(FormStatus.Failed(R.string.tasks_error_timeout), first.state.value.status)

            first.submit()
            val restored = form()
            advanceUntilIdle()
            assertEquals(
                "Call",
                restored.state.value.draft
                    ?.title,
            )
            restored.submit()
            advanceUntilIdle()

            assertEquals(3, editor.created.size)
            assertEquals(
                1,
                editor.created
                    .map { it.first }
                    .distinct()
                    .size,
            )
        }

    @Test
    fun `an empty title is refused before anything is sent`() =
        runTest(dispatcher) {
            val form = form()
            advanceUntilIdle()

            form.submit()
            advanceUntilIdle()

            assertEquals(R.string.tasks_problem_title_required, form.state.value.titleProblem)
            assertEquals(0, editor.created.size)
        }

    @Test
    fun `an existing task is changed, not created`() =
        runTest(dispatcher) {
            val form = form(SavedStateHandle(mapOf(TASK_ID_ARGUMENT to "t1")))
            advanceUntilIdle()

            form.submit()
            advanceUntilIdle()

            assertEquals("t1", editor.updated.single().first)
        }

    @Test
    fun `a form that can't load says why and can try again`() =
        runTest(dispatcher) {
            editor.loadFailure = AppError.Offline
            val form = form()
            advanceUntilIdle()
            assertEquals(R.string.tasks_error_offline, form.state.value.loadError)

            editor.loadFailure = null
            form.load()
            advanceUntilIdle()

            assertEquals(null, form.state.value.loadError)
        }

    /** A notification can name a task that has since been deleted. */
    @Test
    fun `a task that was deleted says so`() =
        runTest(dispatcher) {
            editor.loadFailure = AppError.NotFound

            val form = form(SavedStateHandle(mapOf(TASK_ID_ARGUMENT to "gone")))
            advanceUntilIdle()

            assertEquals(R.string.tasks_error_gone, form.state.value.loadError)
        }
}
