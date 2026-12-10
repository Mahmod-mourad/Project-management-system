package com.rafqio.projects.feature.auth.domain

internal enum class FieldProblem { Required, NotAnEmail }

/** Checked on the phone so the form can speak before a round trip. The server checks again. */
internal object CredentialRules {
    // Looser than the server's check on purpose: anything it still rejects
    // comes back as a 400, and a valid address is never blocked here.
    private val emailShape = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")

    fun email(value: String): FieldProblem? =
        when {
            value.isBlank() -> FieldProblem.Required
            !emailShape.matches(value.trim()) -> FieldProblem.NotAnEmail
            else -> null
        }

    fun loginPassword(value: String): FieldProblem? = if (value.isEmpty()) FieldProblem.Required else null
}
