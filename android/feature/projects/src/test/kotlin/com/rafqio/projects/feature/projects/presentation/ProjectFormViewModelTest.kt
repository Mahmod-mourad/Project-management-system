package com.rafqio.projects.feature.projects.presentation

import androidx.lifecycle.SavedStateHandle
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.FormStatus
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.core.testing.FakeSessions
import com.rafqio.projects.feature.projects.FakeProjectEditor
import com.rafqio.projects.feature.projects.R
import com.rafqio.projects.feature.projects.usecase.CanManageProjectsUseCase
import com.rafqio.projects.feature.projects.usecase.OpenProjectFormUseCase
import com.rafqio.projects.feature.projects.usecase.SaveProjectUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectFormViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val editor = FakeProjectEditor()
    private val arguments = SavedStateHandle()

    private fun form(handle: SavedStateHandle = arguments) =
        ProjectFormViewModel(handle, OpenProjectFormUseCase(editor), SaveProjectUseCase(editor))

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a double tap and a retry are one project to the server`() =
        runTest(dispatcher) {
            editor.saveFailure = AppError.Timeout
            val form = form()
            advanceUntilIdle()
            form.edit { it.copy(name = "Launch") }

            form.submit()
            form.submit()
            advanceUntilIdle()
            assertEquals(1, editor.created.size)
            assertEquals(FormStatus.Failed(R.string.projects_error_timeout), form.state.value.status)

            form.submit()
            advanceUntilIdle()

            assertEquals(
                1,
                editor.created
                    .map { it.first }
                    .distinct()
                    .size,
            )
        }

    @Test
    fun `an end before the start is refused before anything is sent`() =
        runTest(dispatcher) {
            val form = form()
            advanceUntilIdle()
            form.edit {
                it.copy(name = "x", startDate = LocalDate.of(2026, 5, 2), endDate = LocalDate.of(2026, 5, 1))
            }

            form.submit()
            advanceUntilIdle()

            assertEquals(R.string.projects_problem_dates, form.state.value.datesProblem)
            assertEquals(0, editor.created.size)
        }

    @Test
    fun `an edit is compared with what it started from, even after the app was killed`() =
        runTest(dispatcher) {
            val handle = SavedStateHandle(mapOf(PROJECT_ID_ARGUMENT to "p"))
            val first = form(handle)
            advanceUntilIdle()
            first.edit { it.copy(name = "Renamed", memberIds = setOf("a", "b")) }
            editor.project = editor.project.copy(name = "Changed by someone else")

            val restored = form(handle)
            advanceUntilIdle()
            restored.submit()
            advanceUntilIdle()

            val (before, after) = editor.updated.single()
            assertEquals("Web", before.name)
            assertEquals("Renamed", after.name)
            assertEquals(setOf("a", "b"), after.memberIds)
        }

    @Test
    fun `a problem stays until the field it is about changes`() =
        runTest(dispatcher) {
            val form = form()
            advanceUntilIdle()
            form.edit { it.copy(startDate = LocalDate.of(2026, 5, 2), endDate = LocalDate.of(2026, 5, 1)) }
            form.submit()

            form.edit { it.copy(memberIds = setOf("a")) }

            assertEquals(R.string.projects_problem_name_required, form.state.value.nameProblem)
            assertEquals(R.string.projects_problem_dates, form.state.value.datesProblem)
            form.edit { it.copy(name = "x", endDate = null) }
            assertEquals(null, form.state.value.nameProblem)
            assertEquals(null, form.state.value.datesProblem)
        }

    @Test
    fun `spaces already on the server are not a change`() =
        runTest(dispatcher) {
            editor.project = editor.project.copy(description = "From the web\n")
            val form = form(SavedStateHandle(mapOf(PROJECT_ID_ARGUMENT to "p")))
            advanceUntilIdle()
            form.edit { it.copy(name = "Renamed") }

            form.submit()
            advanceUntilIdle()

            val (before, after) = editor.updated.single()
            assertEquals(before.description, after.description)
        }

    @Test
    fun `a very long description is not saved with the screen, and the edit is still an edit`() =
        runTest(dispatcher) {
            editor.project = editor.project.copy(description = "x".repeat(200_000))
            val handle = SavedStateHandle(mapOf(PROJECT_ID_ARGUMENT to "p"))
            val form = form(handle)
            advanceUntilIdle()
            form.edit { it.copy(name = "Renamed") }

            form.submit()
            advanceUntilIdle()

            assertEquals(1, editor.updated.size)
            assertEquals(0, editor.created.size)
            assertEquals(listOf(PROJECT_ID_ARGUMENT), handle.keys().toList())
        }

    @Test
    fun `only managers and admins are offered the form`() {
        val offered =
            listOf("admin", "manager", "member", "someday").associateWith { role ->
                val session = Session("t", "me", "org", role)
                CanManageProjectsUseCase(FakeSessions(initial = SessionState.SignedIn(session)))()
            }

        assertEquals(mapOf("admin" to true, "manager" to true, "member" to false, "someday" to false), offered)
    }
}
