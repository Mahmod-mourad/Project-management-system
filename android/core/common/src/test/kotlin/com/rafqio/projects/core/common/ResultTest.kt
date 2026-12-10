package com.rafqio.projects.core.common

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ResultTest {
    @Test
    fun `map transforms a success`() {
        val result: Result<Int, AppError> = Result.Success(2)

        assertEquals(Result.Success("2"), result.map { it.toString() })
    }

    @Test
    fun `map passes a failure through without calling the transform`() {
        val result: Result<Int, AppError> = Result.Failure(AppError.NotFound)

        val mapped = result.map<Int, AppError, String> { error("transform must not run") }

        assertEquals(Result.Failure(AppError.NotFound), mapped)
    }

    @Test
    fun `andThen runs the next step with the value of a success`() {
        val result: Result<Int, AppError> = Result.Success(2)

        assertEquals(Result.Success("2"), result.andThen { Result.Success(it.toString()) })
    }

    @Test
    fun `andThen returns the next step's failure`() {
        val result: Result<Int, AppError> = Result.Success(2)

        assertEquals(Result.Failure(AppError.Unexpected), result.andThen { Result.Failure(AppError.Unexpected) })
    }

    @Test
    fun `andThen stops at a failure without running the next step`() {
        val result: Result<Int, AppError> = Result.Failure(AppError.NotFound)

        val next = result.andThen<Int, AppError, String> { error("next step must not run") }

        assertEquals(Result.Failure(AppError.NotFound), next)
    }
}
