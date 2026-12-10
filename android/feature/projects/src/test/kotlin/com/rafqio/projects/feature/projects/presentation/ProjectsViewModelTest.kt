package com.rafqio.projects.feature.projects.presentation

import androidx.lifecycle.SavedStateHandle
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.feature.projects.FakeProjectRepository
import com.rafqio.projects.feature.projects.signedIn
import com.rafqio.projects.feature.projects.usecase.CanManageProjectsUseCase
import com.rafqio.projects.feature.projects.usecase.LoadMoreProjectsUseCase
import com.rafqio.projects.feature.projects.usecase.ObserveProjectUseCase
import com.rafqio.projects.feature.projects.usecase.ObserveProjectsUseCase
import com.rafqio.projects.feature.projects.usecase.RefreshProjectUseCase
import com.rafqio.projects.feature.projects.usecase.RefreshProjectsUseCase
import com.rafqio.projects.feature.projects.usecase.SearchProjectsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val projects = FakeProjectRepository()
    private val sessions = signedIn()
    private val viewModel by lazy {
        ProjectsViewModel(
            ObserveProjectsUseCase(projects, sessions),
            RefreshProjectsUseCase(projects, sessions),
            LoadMoreProjectsUseCase(projects, sessions),
            SearchProjectsUseCase(projects),
            CanManageProjectsUseCase(sessions),
        )
    }

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `searches once typing pauses, with the text trimmed and cut`() =
        runTest(dispatcher) {
            viewModel.onSearch("a")
            advanceTimeBy(PROJECT_SEARCH_PAUSE_MILLIS / 2)
            viewModel.onSearch(" " + "b".repeat(120))
            advanceUntilIdle()

            assertEquals(listOf("b".repeat(100)), projects.searches)
            assertEquals(
                "Found",
                viewModel.state.value.found
                    ?.data
                    ?.single()
                    ?.name,
            )
        }

    @Test
    fun `emptying the search goes back to the saved list`() =
        runTest(dispatcher) {
            viewModel.onSearch("a")
            advanceUntilIdle()

            viewModel.onSearch("")

            assertEquals(null, viewModel.state.value.found)
        }

    @Test
    fun `a failed load more says why, and a refresh forgets it`() =
        runTest(dispatcher) {
            viewModel
            advanceUntilIdle()
            projects.failure = AppError.Offline
            viewModel.onLoadMore()
            advanceUntilIdle()
            assertEquals(AppError.Offline, viewModel.state.value.loadMoreError)

            projects.failure = null
            viewModel.onRefresh()

            assertEquals(null, viewModel.state.value.loadMoreError)
        }

    @Test
    fun `refreshing a search that fails keeps what it had found`() =
        runTest(dispatcher) {
            viewModel.onSearch("a")
            advanceUntilIdle()
            projects.failure = AppError.Offline

            viewModel.onRefresh()
            advanceUntilIdle()

            val found = viewModel.state.value.found
            assertEquals("Found", found?.data?.single()?.name)
            assertEquals(AppError.Offline, found?.error)
        }

    @Test
    fun `a load more that works clears the offline note`() =
        runTest(dispatcher) {
            projects.failure = AppError.Offline
            viewModel
            advanceUntilIdle()
            projects.failure = null

            viewModel.onLoadMore()
            advanceUntilIdle()

            assertEquals(null, viewModel.list.value.error)
        }

    @Test
    fun `the detail screen loads the project it was opened for`() =
        runTest(dispatcher) {
            ProjectDetailViewModel(
                SavedStateHandle(mapOf(PROJECT_ID_ARGUMENT to "p1")),
                ObserveProjectUseCase(projects, sessions),
                RefreshProjectUseCase(projects, sessions),
                CanManageProjectsUseCase(sessions),
            )
            advanceUntilIdle()

            assertEquals(listOf("p1"), projects.detailsAskedFor)
        }
}
