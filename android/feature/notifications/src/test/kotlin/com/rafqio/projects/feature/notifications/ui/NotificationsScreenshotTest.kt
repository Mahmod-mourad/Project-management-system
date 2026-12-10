package com.rafqio.projects.feature.notifications.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.CachedState
import com.rafqio.projects.core.designsystem.ProjectsTheme
import com.rafqio.projects.feature.notifications.domain.NotificationList
import com.rafqio.projects.feature.notifications.notification
import com.rafqio.projects.feature.notifications.presentation.NotificationsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

/** Each state that changes what's on screen, light and dark, plus 200% text. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class NotificationsScreenshotTest(
    private val shot: Shot,
) {
    class Shot(
        val name: String,
        /** Text that must be on screen, so a blank render can't pass. */
        val shows: String,
        val dark: Boolean = false,
        val fontScale: Float = 1f,
        val content: @Composable () -> Unit,
    ) {
        override fun toString() = name
    }

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun screenshot() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, shot.fontScale)) {
                ProjectsTheme(darkTheme = shot.dark) { shot.content() }
            }
        }
        compose.mainClock.advanceTimeBy(CLOCK_STEP_MILLIS)
        compose.onNodeWithText(shot.shows).assertIsDisplayed()
        compose.onRoot().captureRoboImage("src/test/screenshots/notifications_${shot.name}.png")
    }

    companion object {
        private const val CLOCK_STEP_MILLIS = 500L

        // Noon, so the date is the same in every time zone the tests run in.
        private val sent = Instant.parse("2026-12-10T12:00:00Z")
        private val list =
            CachedState(
                NotificationList(
                    listOf(notification("1").copy(sentAt = sent), notification("2", read = true)),
                    hasMore = true,
                ),
                refreshing = false,
            )
        private val empty = CachedState(NotificationList(emptyList(), hasMore = false), refreshing = false)

        @Composable
        private fun Screen(state: CachedState<NotificationList>) =
            NotificationsContent(state, NotificationsUiState(), NotificationsActions())

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shots(): List<Array<Any>> =
            listOf(
                Shot("list_light", "Load more") { Screen(list) },
                Shot("list_dark", "Load more", dark = true) { Screen(list) },
                Shot("list_font200", "Mark all as read", fontScale = 2f) { Screen(list) },
                Shot("empty_light", "Nothing yet.") { Screen(empty) },
                Shot("offline_light", "You're offline.") {
                    Screen(CachedState(refreshing = false, error = AppError.Offline))
                },
            ).map { arrayOf(it) }
    }
}
