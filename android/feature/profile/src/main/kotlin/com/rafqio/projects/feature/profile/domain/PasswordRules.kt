package com.rafqio.projects.feature.profile.domain

internal enum class PasswordProblem { Required, TooShort, DoesNotMatch }

/** The same checks the server makes, so a mistake shows before the request. */
internal object PasswordRules {
    const val MIN_LENGTH = 8

    fun current(value: String): PasswordProblem? = if (value.isEmpty()) PasswordProblem.Required else null

    fun new(value: String): PasswordProblem? =
        when {
            value.isEmpty() -> PasswordProblem.Required
            value.length < MIN_LENGTH -> PasswordProblem.TooShort
            else -> null
        }

    fun repeated(
        value: String,
        new: String,
    ): PasswordProblem? =
        when {
            value.isEmpty() -> PasswordProblem.Required
            value != new -> PasswordProblem.DoesNotMatch
            else -> null
        }
}
