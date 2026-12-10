package com.rafqio.projects.feature.startup.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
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
import com.rafqio.projects.feature.startup.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Each state that changes what's on screen, light and dark, plus 200% text.
 * The clock is paused and moved a fixed step, and each shot asserts a message
 * is on screen first, so a blank render can't pass.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class StartupScreenshotTest(
    private val shot: Shot,
) {
    class Shot(
        val name: String,
        @param:StringRes val message: Int,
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
        val context = ApplicationProvider.getApplicationContext<Context>()
        compose.onNodeWithText(context.getString(shot.message)).assertIsDisplayed()
        compose.onRoot().captureRoboImage("src/test/screenshots/startup_${shot.name}.png")
    }

    companion object {
        private const val CLOCK_STEP_MILLIS = 500L

        @Composable
        private fun Update() = UpdateRequiredContent(onUpdate = {})

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shots(): List<Array<Any>> =
            listOf(
                Shot("update_light", R.string.startup_update_message) { Update() },
                Shot("update_dark", R.string.startup_update_message, dark = true) { Update() },
                Shot("update_font200", R.string.startup_update_message, fontScale = 2f) { Update() },
            ).map { arrayOf(it) }
    }
}
