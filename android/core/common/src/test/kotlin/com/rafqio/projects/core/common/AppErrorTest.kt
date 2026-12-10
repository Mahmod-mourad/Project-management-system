package com.rafqio.projects.core.common

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AppErrorTest {
    // The check here is the compiler's: this `when` has no else branch, so
    // adding a kind to AppError stops this file from building, the same way
    // it stops every ViewModel's error mapping until the new kind is handled.
    private fun name(error: AppError): String =
        when (error) {
            is AppError.Validation -> "validation"
            AppError.Unauthorized -> "unauthorized"
            AppError.Forbidden -> "forbidden"
            AppError.NotFound -> "not found"
            is AppError.Conflict -> "conflict"
            AppError.RateLimited -> "rate limited"
            AppError.ExternalFailure -> "external failure"
            AppError.Offline -> "offline"
            AppError.Timeout -> "timeout"
            AppError.Unexpected -> "unexpected"
        }

    @Test
    fun `every kind is handled without an else branch`() {
        assertEquals("offline", name(AppError.Offline))
    }
}
