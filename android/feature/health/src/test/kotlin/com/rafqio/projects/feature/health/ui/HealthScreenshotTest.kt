package com.rafqio.projects.feature.health.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.rafqio.projects.core.designsystem.ProjectsTheme
import com.rafqio.projects.feature.health.R
import com.rafqio.projects.feature.health.domain.ServerStatus
import com.rafqio.projects.feature.health.presentation.HealthUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every state of the health screen, light and dark, plus 200% text, as
 * reference images in src/test/screenshots. Record with recordRoborazziDebug
 * after a deliberate change; CI's verifyRoborazziDebug fails on any other.
 *
 * The clock is paused and moved a fixed step: the checking spinner never
 * stops, so waiting for the screen to go idle would wait forever, and a fixed
 * step puts the spinner at the same angle on every run.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class HealthScreenshotTest(
    private val shot: Shot,
) {
    class Shot(
        val name: String,
        val state: HealthUiState,
        @param:StringRes val message: Int,
        val dark: Boolean,
        val fontScale: Float = 1f,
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
                ProjectsTheme(darkTheme = shot.dark) { HealthContent(shot.state, onRetry = {}) }
            }
        }
        compose.mainClock.advanceTimeBy(CLOCK_STEP_MILLIS)
        // A blank render would match a blank reference; this can't pass blank.
        val context = ApplicationProvider.getApplicationContext<Context>()
        compose.onNodeWithText(context.getString(shot.message)).assertIsDisplayed()
        compose.onRoot().captureRoboImage("src/test/screenshots/health_${shot.name}.png")
    }

    companion object {
        private const val CLOCK_STEP_MILLIS = 500L
        private val offline = HealthUiState.Error(R.string.health_error_offline, canRetry = true)
        private val states =
            listOf(
                Triple("checking", HealthUiState.Checking, R.string.health_checking),
                Triple("waking", HealthUiState.Waking, R.string.health_waking),
                Triple("up", HealthUiState.Ready(ServerStatus.Up), R.string.health_up),
                Triple("degraded", HealthUiState.Ready(ServerStatus.Degraded), R.string.health_degraded),
                Triple("offline", offline, R.string.health_error_offline),
            )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shots(): List<Array<Any>> =
            states
                .flatMap { (name, state, message) ->
                    listOf(false, true).map { dark ->
                        Shot("${name}_${if (dark) "dark" else "light"}", state, message, dark)
                    }
                }.plus(
                    listOf(
                        // The longest message, next to the spinner.
                        Shot(
                            "waking_font200",
                            HealthUiState.Waking,
                            R.string.health_waking,
                            dark = false,
                            fontScale = 2f,
                        ),
                        Shot("offline_font200", offline, R.string.health_error_offline, dark = false, fontScale = 2f),
                    ),
                ).map { arrayOf(it) }
    }
}
