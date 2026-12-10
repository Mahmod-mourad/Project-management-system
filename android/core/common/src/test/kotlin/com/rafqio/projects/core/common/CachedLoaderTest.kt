package com.rafqio.projects.core.common

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val SETTLE_MILLIS = 10L

@OptIn(ExperimentalCoroutinesApi::class)
class CachedLoaderTest {
    private val saved = MutableStateFlow<String?>(null)
    private var calls = 0
    private var answer: Result<Unit, AppError> = Result.Success(Unit)

    @Test
    fun `keeps showing the saved copy when the refresh fails`() =
        runTest {
            saved.value = "old"
            answer = Result.Failure(AppError.Offline)
            val loader = CachedLoader(backgroundScope, saved) { fetch() }
            settle()

            assertEquals(CachedState("old", refreshing = false, error = AppError.Offline), loader.state.value)
        }

    @Test
    fun `a good refresh clears the error and follows the new copy`() =
        runTest {
            answer = Result.Failure(AppError.Offline)
            val loader = CachedLoader(backgroundScope, saved) { fetch() }
            settle()

            answer = Result.Success(Unit)
            loader.refresh()
            saved.value = "new"
            settle()

            assertEquals(CachedState("new", refreshing = false), loader.state.value)
        }

    @Test
    fun `asking again while one is running sends nothing`() =
        runTest {
            val loader = CachedLoader(backgroundScope, saved) { fetch() }
            loader.refresh()
            settle()

            assertEquals(1, calls)
        }

    private fun TestScope.settle() {
        advanceTimeBy(SETTLE_MILLIS)
        runCurrent()
    }

    private suspend fun fetch(): Result<Unit, AppError> {
        calls++
        delay(1)
        return answer
    }
}
