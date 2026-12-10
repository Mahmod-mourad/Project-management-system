package com.rafqio.projects.feature.tasks.presentation

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.feature.tasks.FakeTaskRepository
import com.rafqio.projects.feature.tasks.R
import com.rafqio.projects.feature.tasks.signedIn
import com.rafqio.projects.feature.tasks.task
import com.rafqio.projects.feature.tasks.usecase.LoadMoreMyTasksUseCase
import com.rafqio.projects.feature.tasks.usecase.ObserveMyTasksUseCase
import com.rafqio.projects.feature.tasks.usecase.RefreshMyTasksUseCase
import com.rafqio.projects.feature.tasks.usecase.SearchMyTasksUseCase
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
class MyTasksViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val tasks = FakeTaskRepository()
    private val sessions = signedIn()
    private val viewModel by lazy {
        MyTasksViewModel(
            ObserveMyTasksUseCase(tasks, sessions),
            RefreshMyTasksUseCase(tasks, sessions),
            LoadMoreMyTasksUseCase(tasks, sessions),
            SearchMyTasksUseCase(tasks, sessions),
        )
    }

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private fun shown() = viewModel.state.value.content

    @Test
    fun `loads, then shows what the server has`() =
        runTest(dispatcher) {
            assertEquals(TasksContent.Loading, shown())
            advanceUntilIdle()

            assertEquals(TasksContent.Tasks(listOf(task("1"))), shown())
            assertEquals(null, viewModel.state.value.notice)
        }

    @Test
    fun `offline with a saved list shows it and says it is old`() =
        runTest(dispatcher) {
            tasks.cache.value = listOf(task("saved"))
            tasks.failWith = AppError.Offline
            viewModel
            advanceUntilIdle()

            assertEquals(TasksContent.Tasks(listOf(task("saved"))), shown())
            assertEquals(R.string.tasks_error_offline, viewModel.state.value.notice)
        }

    @Test
    fun `offline with nothing saved is an error with a way back`() =
        runTest(dispatcher) {
            tasks.failWith = AppError.Offline
            viewModel
            advanceUntilIdle()
            assertEquals(TasksContent.Failed(R.string.tasks_error_offline), shown())

            tasks.failWith = null
            viewModel.onEvent(MyTasksEvent.Refresh)
            advanceUntilIdle()

            assertEquals(TasksContent.Tasks(listOf(task("1"))), shown())
        }

    @Test
    fun `no tasks is empty, not loading`() =
        runTest(dispatcher) {
            tasks.onServer = emptyList()
            viewModel
            advanceUntilIdle()

            assertEquals(TasksContent.Empty, shown())
        }

    @Test
    fun `load more adds to the list once, and only when there is more`() =
        runTest(dispatcher) {
            tasks.hasMore = true
            viewModel
            advanceUntilIdle()

            viewModel.onEvent(MyTasksEvent.LoadMore)
            viewModel.onEvent(MyTasksEvent.LoadMore)
            advanceUntilIdle()
            viewModel.onEvent(MyTasksEvent.LoadMore)
            advanceUntilIdle()

            assertEquals(1, tasks.loads)
            assertEquals(TasksContent.Tasks(listOf(task("1"), task("more"))), shown())
        }

    @Test
    fun `a failed load more is reported by the button, not over the list`() =
        runTest(dispatcher) {
            tasks.hasMore = true
            viewModel
            advanceUntilIdle()
            tasks.failWith = AppError.Offline

            viewModel.onEvent(MyTasksEvent.LoadMore)
            advanceUntilIdle()

            assertEquals(R.string.tasks_error_offline, viewModel.state.value.loadMoreError)
            assertEquals(null, viewModel.state.value.notice)
        }

    @Test
    fun `search waits for typing to pause, and clearing it brings the list back`() =
        runTest(dispatcher) {
            tasks.onServer = listOf(task("1", "Ship"), task("2", "Test"))
            viewModel
            advanceUntilIdle()

            viewModel.onEvent(MyTasksEvent.SearchChanged("Te"))
            advanceTimeBy(SEARCH_PAUSE_MILLIS / 2)
            viewModel.onEvent(MyTasksEvent.SearchChanged("Tes"))
            advanceUntilIdle()
            assertEquals(listOf("Tes"), tasks.searches)
            assertEquals(TasksContent.Tasks(listOf(task("2", "Test"))), shown())

            viewModel.onEvent(MyTasksEvent.SearchChanged(""))
            advanceUntilIdle()

            assertEquals(TasksContent.Tasks(tasks.onServer), shown())
        }

    @Test
    fun `a search with no match says so`() =
        runTest(dispatcher) {
            viewModel
            advanceUntilIdle()

            viewModel.onEvent(MyTasksEvent.SearchChanged("zzz"))
            advanceUntilIdle()

            assertEquals(TasksContent.NothingFound, shown())
        }

    @Test
    fun `a failed refresh says nothing over search results`() =
        runTest(dispatcher) {
            tasks.takesMillis = SEARCH_PAUSE_MILLIS * 4
            tasks.failWith = AppError.Offline
            viewModel
            viewModel.onEvent(MyTasksEvent.SearchChanged("Task"))
            advanceUntilIdle()

            assertEquals(null, viewModel.state.value.notice)
        }

    @Test
    fun `a very long search is cut to what the server accepts`() =
        runTest(dispatcher) {
            viewModel
            advanceUntilIdle()

            viewModel.onEvent(MyTasksEvent.SearchChanged("x".repeat(150)))
            advanceUntilIdle()

            assertEquals(100, tasks.searches.single().length)
        }
}
