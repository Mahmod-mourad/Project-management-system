package com.rafqio.projects.feature.dashboard.ui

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
import com.rafqio.projects.feature.dashboard.domain.Summary
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Each state that changes what's on screen, light and dark, plus 200% text. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class DashboardScreenshotTest(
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
        compose.onRoot().captureRoboImage("src/test/screenshots/dashboard_${shot.name}.png")
    }

    companion object {
        private const val CLOCK_STEP_MILLIS = 500L

        private val loaded = CachedState(Summary(5, 1, 6, 2, 4, 10, 3, 2, 1), refreshing = false)
        private val stale = loaded.copy(error = AppError.Offline)
        private val failed = CachedState<Summary>(refreshing = false, error = AppError.Offline)

        @Composable
        private fun Dashboard(state: CachedState<Summary>) = DashboardContent(state, onRefresh = {})

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shots(): List<Array<Any>> =
            listOf(
                Shot("loaded_light", "My tasks") { Dashboard(loaded) },
                Shot("loaded_dark", "My tasks", dark = true) { Dashboard(loaded) },
                Shot("loaded_font200", "My tasks", fontScale = 2f) { Dashboard(loaded) },
                Shot("stale_light", "You're offline. Showing what was saved last.") { Dashboard(stale) },
                Shot("failed_light", "Try again") { Dashboard(failed) },
            ).map { arrayOf(it) }
    }
}
