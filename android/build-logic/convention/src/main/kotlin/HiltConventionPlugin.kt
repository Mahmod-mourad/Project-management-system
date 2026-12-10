import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * Hilt through KSP. An Android module gets the Hilt Gradle plugin and
 * hilt-android; a plain Kotlin module (core/network) gets hilt-core, which is
 * enough to declare a @Module that the app's component picks up.
 */
class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.google.devtools.ksp")
            val android = pluginManager.hasPlugin("com.android.application") ||
                pluginManager.hasPlugin("com.android.library")
            if (android) pluginManager.apply("com.google.dagger.hilt.android")

            // Dagger reads Kotlin metadata with kotlin-metadata-jvm, and the
            // version it ships stops at Kotlin 2.4 ("maximum supported version
            // is 2.4.0"). The library reads older metadata too, so match it to
            // the project's Kotlin, on the annotation processors' classpaths
            // only. Remove it when a Dagger release reads Kotlin 2.5 metadata:
            // the build then passes without it.
            val kotlinVersion = libs.findVersion("kotlin").get().requiredVersion
            val processorClasspath = { name: String ->
                name.startsWith("ksp") ||
                    name.startsWith("hiltAnnotationProcessor") ||
                    (name.startsWith("_agp_internal") && name.endsWith("kspClasspath"))
            }
            configurations.matching { processorClasspath(it.name) }.configureEach {
                resolutionStrategy.eachDependency {
                    if (requested.group == "org.jetbrains.kotlin" && requested.name == "kotlin-metadata-jvm") {
                        useVersion(kotlinVersion)
                        because("Dagger's kotlin-metadata-jvm cannot read Kotlin $kotlinVersion metadata")
                    }
                }
            }

            dependencies {
                add("implementation", libs.findLibrary(if (android) "hilt-android" else "hilt-core").get())
                add("ksp", libs.findLibrary("hilt-compiler").get())
            }
        }
    }
}
