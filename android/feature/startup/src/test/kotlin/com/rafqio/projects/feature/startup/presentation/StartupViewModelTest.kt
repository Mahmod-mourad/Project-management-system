package com.rafqio.projects.feature.startup.presentation

import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.testing.FakeSessions
import com.rafqio.projects.feature.startup.FakeStartupRepository
import com.rafqio.projects.feature.startup.usecase.IsUpdateRequiredUseCase
import com.rafqio.projects.feature.startup.usecase.RefreshSessionUseCase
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

@OptIn(ExperimentalCoroutinesApi::class)
class StartupViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val startup = FakeStartupRepository()
    private val viewModel by lazy {
        StartupViewModel(IsUpdateRequiredUseCase(startup), RefreshSessionUseCase(startup, FakeSessions()) { 0 })
    }

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `an old version is stopped`() =
        runTest(dispatcher) {
            startup.minimum = Result.Success(3)

            viewModel.start(versionCode = 2)
            advanceUntilIdle()

            assertEquals(StartupUiState.UpdateRequired, viewModel.state.value)
        }

    @Test
    fun `a supported version carries on, and a rotation doesn't ask again`() =
        runTest(dispatcher) {
            viewModel.start(versionCode = 1)
            viewModel.start(versionCode = 1)
            advanceUntilIdle()

            assertEquals(StartupUiState.Continue, viewModel.state.value)
            assertEquals(1, startup.versionChecks)
        }
}
