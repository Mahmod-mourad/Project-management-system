import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.project

/**
 * A feature module (feature/<name>): the Android library base, plus Hilt,
 * kotlinx.serialization, the core modules every feature uses, and the
 * ViewModel and test libraries, and screenshot tests for its screens.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("projects.android.compose")
            pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
            pluginManager.apply("projects.hilt")
            configureScreenshotTests()

            dependencies {
                add("implementation", project(":core:common"))
                add("implementation", project(":core:network"))
                add("implementation", project(":core:designsystem"))
                listOf(
                    "kotlinx-serialization-json",
                    "androidx-lifecycle-runtime-compose",
                    "androidx-lifecycle-viewmodel-compose",
                    "androidx-hilt-lifecycle-viewmodel-compose",
                    "androidx-navigation-compose",
                ).forEach { add("implementation", libs.findLibrary(it).get()) }

                add("testImplementation", libs.findLibrary("kotlinx-coroutines-test").get())
                add("testImplementation", libs.findLibrary("okhttp-mockwebserver").get())
            }
        }
    }
}
