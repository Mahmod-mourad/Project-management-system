import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * A plain Android library (core/datastore, core/database): SDK levels,
 * Java 17, the quality checks, and JUnit 5 unit tests. No Compose; a module
 * that draws applies projects.android.compose instead.
 */
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            pluginManager.apply("projects.quality")

            extensions.configure<LibraryExtension> {
                compileSdk {
                    version = release(Sdk.COMPILE) { minorApiLevel = Sdk.COMPILE_MINOR }
                }
                defaultConfig {
                    minSdk = Sdk.MIN
                }
                compileOptions {
                    sourceCompatibility = JavaVersion.toVersion(Sdk.JVM)
                    targetCompatibility = JavaVersion.toVersion(Sdk.JVM)
                }
                testOptions {
                    unitTests.all { it.useJUnitPlatform() }
                }
            }
            configureKotlin()

            dependencies {
                add("testImplementation", platform(libs.findLibrary("junit-bom").get()))
                add("testImplementation", libs.findLibrary("junit-jupiter").get())
                add("testRuntimeOnly", libs.findLibrary("junit-platform-launcher").get())
            }
        }
    }
}
