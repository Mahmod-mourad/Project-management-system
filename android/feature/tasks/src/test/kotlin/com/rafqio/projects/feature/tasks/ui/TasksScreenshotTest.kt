package com.rafqio.projects.feature.tasks.ui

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
import com.rafqio.projects.feature.tasks.R
import com.rafqio.projects.feature.tasks.domain.Named
import com.rafqio.projects.feature.tasks.domain.TaskDraft
import com.rafqio.projects.feature.tasks.presentation.MyTasksUiState
import com.rafqio.projects.feature.tasks.presentation.TaskFormUiState
import com.rafqio.projects.feature.tasks.presentation.TasksContent
import com.rafqio.projects.feature.tasks.task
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
internal class TasksScreenshotTest(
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
        compose.onRoot().captureRoboImage("src/test/screenshots/tasks_${shot.name}.png")
    }

    companion object {
        private const val CLOCK_STEP_MILLIS = 500L

        private val list =
            MyTasksUiState(
                content = TasksContent.Tasks(listOf(task("1", "Write the release notes"), task("2", "Fix login"))),
                canLoadMore = true,
            )
        private val stale = list.copy(notice = R.string.tasks_error_offline, canLoadMore = false)

        @Composable
        private fun Tasks(state: MyTasksUiState) = MyTasksContent(state, onEvent = {})

        @Composable
        private fun Form() =
            TaskFormContent(
                TaskFormUiState(
                    isNew = false,
                    draft = TaskDraft(title = "Write the release notes", description = "For the 1.0 launch."),
                    projects = listOf(Named("p", "Website")),
                ),
                TaskFormActions(),
            )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shots(): List<Array<Any>> =
            listOf(
                Shot("list_light", R.string.tasks_load_more) { Tasks(list) },
                Shot("list_dark", R.string.tasks_load_more, dark = true) { Tasks(list) },
                Shot("list_font200", R.string.tasks_title, fontScale = 2f) { Tasks(list) },
                Shot("stale_light", R.string.tasks_title) { Tasks(stale) },
                Shot("form_light", R.string.tasks_save) { Form() },
                Shot("form_dark", R.string.tasks_save, dark = true) { Form() },
                Shot("form_font200", R.string.tasks_edit_title, fontScale = 2f) { Form() },
                Shot("empty_light", R.string.tasks_empty) { Tasks(MyTasksUiState(content = TasksContent.Empty)) },
            ).map { arrayOf(it) }
    }
}
