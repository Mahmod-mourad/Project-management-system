package com.rafqio.projects.feature.health.presentation

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.feature.health.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource

class HealthUiStateTest {
    @ParameterizedTest(name = "{0}")
    @MethodSource("kinds")
    fun `each error kind gets its own words and a retry`(
        error: AppError,
        message: Int,
    ) {
        assertEquals(HealthUiState.Error(message, canRetry = true), error.toUiState())
    }

    companion object {
        @JvmStatic
        fun kinds() =
            listOf(
                Arguments.of(AppError.Offline, R.string.health_error_offline),
                Arguments.of(AppError.Timeout, R.string.health_error_timeout),
                Arguments.of(AppError.ExternalFailure, R.string.health_error_server_down),
                Arguments.of(AppError.RateLimited, R.string.health_error_rate_limited),
                Arguments.of(AppError.Unexpected, R.string.health_error_unexpected),
                Arguments.of(AppError.NotFound, R.string.health_error_unexpected),
            )
    }
}
