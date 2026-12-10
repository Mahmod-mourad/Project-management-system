import com.android.build.api.dsl.LibraryExtension
import io.github.takahirom.roborazzi.RoborazziExtension
import org.gradle.api.Project
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.gradle.process.CommandLineArgumentProvider
import java.io.File
import java.time.Duration

/**
 * Screenshot tests with Roborazzi on Robolectric (compose-screen). Reference
 * images live in src/test/screenshots and are committed; CI runs
 * verifyRoborazziDebug against them.
 *
 * Robolectric would download its Android SDK jar from Maven Central at test
 * time, outside Gradle, so outside locking and checksum verification. Here
 * Gradle resolves that jar like any dependency and Robolectric reads it from
 * a folder, never the network.
 */
internal fun Project.configureScreenshotTests() {
    pluginManager.apply("io.github.takahirom.roborazzi")
    extensions.configure<RoborazziExtension> {
        outputDir.set(file("src/test/screenshots"))
    }
    extensions.configure<LibraryExtension> {
        // Robolectric runs at this level, so it must match the SDK jar below.
        testOptions.targetSdk = Sdk.TARGET
        testOptions.unitTests.isIncludeAndroidResources = true
    }

    val sdk =
        configurations.create("robolectricSdk") {
            isCanBeConsumed = false
            isTransitive = false
        }
    dependencies {
        add(sdk.name, libs.findLibrary("robolectric-android-all").get())
        listOf(
            "junit4",
            "robolectric",
            "roborazzi",
            "roborazzi-compose",
            "androidx-test-core",
            "androidx-test-espresso-core",
            "androidx-compose-ui-test-junit4",
        )
            .forEach { add("testImplementation", libs.findLibrary(it).get()) }
        add("testRuntimeOnly", libs.findLibrary("junit-vintage-engine").get())
        // The empty activity createComposeRule() launches. Test-only: as
        // debugImplementation it lands in the app's debug APK, exported.
        add("testImplementation", libs.findLibrary("androidx-compose-ui-test-manifest").get())
    }

    // Not under build/: Robolectric 4.18 turns this path into a URL and back
    // without decoding it, so a space anywhere in it ("desctop items") breaks
    // the native graphics loader. The Gradle home rarely has one; if it does,
    // say so here instead of failing deep inside a test.
    val sdkDir = gradle.gradleUserHomeDir.resolve("robolectric-sdk${path.replace(':', '-')}")
    check(' ' !in sdkDir.path) {
        "Robolectric can't read its SDK jar from a path with a space: $sdkDir. Set GRADLE_USER_HOME to one without."
    }
    val syncSdk =
        tasks.register<Sync>("syncRobolectricSdk") {
            from(sdk)
            into(sdkDir)
        }
    tasks.withType<Test>().configureEach {
        dependsOn(syncSdk)
        // Robolectric reads the jar only from here and never downloads it.
        jvmArgumentProviders.add(RobolectricSdkDir(sdkDir))
        systemProperty("robolectric.pixelCopyRenderMode", "hardware")
        // A render loop that never settles must fail the build, not hang it.
        timeout.set(Duration.ofMinutes(TEST_TIMEOUT_MINUTES))
    }
}

private const val TEST_TIMEOUT_MINUTES = 10L

/**
 * Passes the SDK folder to Robolectric without making its absolute path a
 * task input: the path differs per machine, and as an input it would give
 * every machine its own build-cache key for the same tests.
 */
private class RobolectricSdkDir(
    @get:Internal val dir: File,
) : CommandLineArgumentProvider {
    override fun asArguments() = listOf("-Drobolectric.dependency.dir=${dir.absolutePath}")
}
