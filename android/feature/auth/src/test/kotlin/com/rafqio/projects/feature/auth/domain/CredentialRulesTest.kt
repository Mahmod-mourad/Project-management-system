package com.rafqio.projects.feature.auth.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Checked early so the form can say what's wrong. */
class CredentialRulesTest {
    @Test
    fun `an email is required and needs an at sign and a dot after it`() {
        assertEquals(FieldProblem.Required, CredentialRules.email("  "))
        assertEquals(FieldProblem.NotAnEmail, CredentialRules.email("nour"))
        assertEquals(FieldProblem.NotAnEmail, CredentialRules.email("nour@example"))
        assertEquals(FieldProblem.NotAnEmail, CredentialRules.email("nour hassan@example.com"))
        assertNull(CredentialRules.email(" nour@example.com "))
    }

    @Test
    fun `logging in only needs some password`() {
        assertEquals(FieldProblem.Required, CredentialRules.loginPassword(""))
        assertNull(CredentialRules.loginPassword("x"))
    }
}
