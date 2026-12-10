package com.rafqio.projects.feature.health.presentation

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.health.R
import com.rafqio.projects.feature.health.domain.HealthRepository
import com.rafqio.projects.feature.health.domain.ServerStatus
import com.rafqio.projects.feature.health.usecase.CheckServerUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HealthViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeHealthRepository()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel() = HealthViewModel(CheckServerUseCase(repository)).also { runCurrent() }

    @Test
    fun `an up server shows ready`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            advanceUntilIdle()

            assertEquals(HealthUiState.Ready(ServerStatus.Up), viewModel.state.value)
        }

    @Test
    fun `offline shows its own message and a retry`() =
        runTest(dispatcher) {
            repository.result = Result.Failure(AppError.Offline)

            val viewModel = viewModel()
            advanceUntilIdle()

            assertEquals(HealthUiState.Error(R.string.health_error_offline, canRetry = true), viewModel.state.value)
        }

    @Test
    fun `a slow first call says the server is waking`() =
        runTest(dispatcher) {
            repository.delayMillis = 30_000

            val viewModel = viewModel()
            assertEquals(HealthUiState.Checking, viewModel.state.value)

            advanceTimeBy(WAKE_HINT_AFTER_MILLIS - 1)
            assertEquals(HealthUiState.Checking, viewModel.state.value)

            advanceTimeBy(2)
            assertEquals(HealthUiState.Waking, viewModel.state.value)

            advanceUntilIdle()
            assertEquals(HealthUiState.Ready(ServerStatus.Up), viewModel.state.value)
        }

    @Test
    fun `a retry while a check is running is ignored`() =
        runTest(dispatcher) {
            repository.delayMillis = 1_000
            val viewModel = viewModel()

            viewModel.retry()
            viewModel.retry()
            advanceUntilIdle()

            assertEquals(1, repository.calls)
        }

    @Test
    fun `a tap on retry while the server is waking sends no second request`() =
        runTest(dispatcher) {
            repository.delayMillis = 30_000
            val viewModel = viewModel()
            advanceTimeBy(WAKE_HINT_AFTER_MILLIS + 1)

            viewModel.retry()
            advanceUntilIdle()

            assertEquals(1, repository.calls)
            assertEquals(HealthUiState.Ready(ServerStatus.Up), viewModel.state.value)
        }

    @Test
    fun `a retry after an error checks again`() =
        runTest(dispatcher) {
            repository.result = Result.Failure(AppError.Timeout)
            val viewModel = viewModel()
            advanceUntilIdle()

            repository.result = Result.Success(ServerStatus.Up)
            viewModel.retry()
            advanceUntilIdle()

            assertEquals(2, repository.calls)
            assertEquals(HealthUiState.Ready(ServerStatus.Up), viewModel.state.value)
        }

    private class FakeHealthRepository : HealthRepository {
        var result: Result<ServerStatus, AppError> = Result.Success(ServerStatus.Up)
        var delayMillis = 0L
        var calls = 0

        override suspend fun check(): Result<ServerStatus, AppError> {
            calls++
            delay(delayMillis)
            return result
        }
    }
}
