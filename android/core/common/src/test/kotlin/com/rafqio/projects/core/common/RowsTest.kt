package com.rafqio.projects.core.common

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RowsTest {
    private val asked = mutableListOf<Pair<Int, Int>>()

    private fun server(total: Int): suspend (Int, Int) -> Result<List<Int>, AppError> =
        { limit, offset ->
            asked += limit to offset
            Result.Success((0 until total).drop(offset).take(limit))
        }

    @Test
    fun `asks in as many parts as the server's limit needs`() =
        runTest {
            val answer = fetchRows(wanted = 150, server(total = 400))

            assertEquals(listOf(100 to 0, 50 to 100), asked)
            assertEquals(Result.Success(Rows((0 until 150).toList(), hasMore = true)), answer)
        }

    @Test
    fun `stops at the end of what the server has`() =
        runTest {
            val answer = fetchRows(wanted = 150, server(total = 20))

            assertEquals(listOf(100 to 0), asked)
            assertEquals(false, (answer as Result.Success).value.hasMore)
        }

    @Test
    fun `a failed part fails the whole`() =
        runTest {
            val answer = fetchRows<Int>(wanted = 30) { _, _ -> Result.Failure(AppError.Offline) }

            assertEquals(Result.Failure(AppError.Offline), answer)
        }

    @Test
    fun `rounds up to whole pages`() {
        assertEquals(listOf(30, 30, 60, 60), listOf(0, 30, 31, 60).map { wholePages(it, 30) })
    }
}
