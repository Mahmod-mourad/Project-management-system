package com.rafqio.projects.feature.projects.ui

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
import com.rafqio.projects.feature.projects.domain.Person
import com.rafqio.projects.feature.projects.domain.ProjectDetail
import com.rafqio.projects.feature.projects.domain.ProjectDraft
import com.rafqio.projects.feature.projects.domain.ProjectList
import com.rafqio.projects.feature.projects.domain.ProjectStatus
import com.rafqio.projects.feature.projects.domain.ProjectTask
import com.rafqio.projects.feature.projects.presentation.ProjectFormUiState
import com.rafqio.projects.feature.projects.presentation.ProjectsUiState
import com.rafqio.projects.feature.projects.project
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Each state that changes what's on screen, light and dark, plus 200% text. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class ProjectsScreenshotTest(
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
        compose.onRoot().captureRoboImage("src/test/screenshots/projects_${shot.name}.png")
    }

    companion object {
        private const val CLOCK_STEP_MILLIS = 500L

        private val list =
            CachedState(
                ProjectList(listOf(project("1", "Website relaunch"), project("2", "Mobile app")), hasMore = true),
                refreshing = false,
            )
        private val empty = CachedState(ProjectList(emptyList(), hasMore = false), refreshing = false)
        private val detail =
            CachedState(
                ProjectDetail(
                    name = "Website relaunch",
                    description = "The new public site.",
                    status = ProjectStatus.InProgress,
                    startDate = LocalDate.of(2026, 11, 1),
                    endDate = LocalDate.of(2027, 1, 15),
                    completedTasks = 1,
                    totalTasks = 2,
                    completionPercent = 50,
                    team = listOf("Sara Ahmed"),
                    tasks = listOf(ProjectTask("1", "Pick the colours", true), ProjectTask("2", "Write copy", false)),
                ),
                refreshing = false,
            )

        @Composable
        private fun Projects(state: CachedState<ProjectList>) =
            ProjectsContent(state, ProjectsUiState(), ProjectsActions())

        @Composable
        private fun Detail(state: CachedState<ProjectDetail>) = ProjectDetailContent(state, onRefresh = {}, onBack = {})

        @Composable
        private fun Form() =
            ProjectFormContent(
                ProjectFormUiState(
                    isNew = false,
                    draft = ProjectDraft(name = "Website relaunch", memberIds = setOf("a")),
                    people = listOf(Person("a", "Sara Ahmed"), Person("b", "Omar Khaled")),
                ),
                ProjectFormActions(),
            )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shots(): List<Array<Any>> =
            listOf(
                Shot("list_light", "Load more") { Projects(list) },
                Shot("list_dark", "Load more", dark = true) { Projects(list) },
                Shot("list_font200", "Website relaunch", fontScale = 2f) { Projects(list) },
                Shot("empty_light", "Your organisation has no projects yet.") { Projects(empty) },
                Shot("form_light", "Save project") { Form() },
                Shot("form_dark", "Save project", dark = true) { Form() },
                Shot("form_font200", "Edit project", fontScale = 2f) { Form() },
                Shot("detail_light", "Pick the colours") { Detail(detail) },
                Shot("detail_dark", "Pick the colours", dark = true) { Detail(detail) },
                Shot("detail_font200", "Website relaunch", fontScale = 2f) { Detail(detail) },
                Shot("detail_gone_light", "This no longer exists.") {
                    Detail(CachedState(refreshing = false, error = AppError.NotFound))
                },
            ).map { arrayOf(it) }
    }
}
