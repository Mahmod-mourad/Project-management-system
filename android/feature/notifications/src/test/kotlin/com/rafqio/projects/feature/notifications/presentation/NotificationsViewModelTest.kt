package com.rafqio.projects.feature.notifications.presentation

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.feature.notifications.FakeNotificationRepository
import com.rafqio.projects.feature.notifications.notification
import com.rafqio.projects.feature.notifications.signedIn
import com.rafqio.projects.feature.notifications.usecase.LoadMoreNotificationsUseCase
import com.rafqio.projects.feature.notifications.usecase.MarkAllNotificationsReadUseCase
import com.rafqio.projects.feature.notifications.usecase.MarkNotificationReadUseCase
import com.rafqio.projects.feature.notifications.usecase.ObserveNotificationsUseCase
import com.rafqio.projects.feature.notifications.usecase.RefreshNotificationsUseCase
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
class NotificationsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeNotificationRepository()

    private fun viewModel(): NotificationsViewModel {
        val sessions = signedIn()
        return NotificationsViewModel(
            ObserveNotificationsUseCase(repository, sessions),
            RefreshNotificationsUseCase(repository, sessions),
            LoadMoreNotificationsUseCase(repository, sessions),
            MarkNotificationReadUseCase(repository, sessions),
            MarkAllNotificationsReadUseCase(repository, sessions),
        )
    }

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `opening marks an unread one, and leaves a read one alone`() =
        runTest(dispatcher) {
            val model = viewModel()

            model.onOpened(notification("a"))
            model.onOpened(notification("b", read = true))
            advanceUntilIdle()

            assertEquals(listOf("a"), repository.marked)
        }

    @Test
    fun `mark all is sent once, says why it failed, and a refresh clears that`() =
        runTest(dispatcher) {
            val model = viewModel()
            advanceUntilIdle()
            repository.failure = AppError.Offline

            model.onMarkAll()
            model.onMarkAll()
            advanceUntilIdle()

            assertEquals(1, repository.markedAll)
            assertEquals(AppError.Offline, model.state.value.markAllError)
            repository.failure = null
            model.onRefresh()
            advanceUntilIdle()
            assertEquals(null, model.state.value.markAllError)
        }
}
