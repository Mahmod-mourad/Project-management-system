package com.rafqio.projects.feature.profile.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val URL = "https://example.com/privacy"

@RunWith(RobolectricTestRunner::class)
internal class PrivacyLinkTest {
    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<String>()

    private fun show(
        url: String,
        handler: UriHandler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            },
    ) = compose.setContent {
        CompositionLocalProvider(LocalUriHandler provides handler) { PrivacyLink(url) }
    }

    @Test
    fun `opens the policy`() {
        show(URL)

        compose.onNodeWithText("Privacy policy").performClick()

        assertEquals(listOf(URL), opened)
    }

    @Test
    fun `is not offered by a build that has no address`() {
        show("")

        compose.onNodeWithText("Privacy policy").assertDoesNotExist()
    }

    /** A phone with no browser: the tap does nothing, and does not crash. */
    @Test
    fun `survives a phone that can't open it`() {
        show(
            URL,
            object : UriHandler {
                override fun openUri(uri: String) = throw IllegalArgumentException("no browser")
            },
        )

        compose.onNodeWithText("Privacy policy").performClick()

        compose.onNodeWithText("Privacy policy").assertExists()
    }
}
