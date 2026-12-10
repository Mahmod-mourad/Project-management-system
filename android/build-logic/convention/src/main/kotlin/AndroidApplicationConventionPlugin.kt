import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** The app module: AGP with its built-in Kotlin, Compose, and the quality checks. */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
            pluginManager.apply("projects.quality")
            pluginManager.apply("projects.hilt")

            extensions.configure<ApplicationExtension> {
                compileSdk {
                    version = release(Sdk.COMPILE) { minorApiLevel = Sdk.COMPILE_MINOR }
                }
                defaultConfig {
                    minSdk = Sdk.MIN
                    targetSdk = Sdk.TARGET
                }
                compileOptions {
                    sourceCompatibility = JavaVersion.toVersion(Sdk.JVM)
                    targetCompatibility = JavaVersion.toVersion(Sdk.JVM)
                }
                buildFeatures {
                    compose = true
                    buildConfig = true
                }
                // The app's lint run covers every module it depends on, so CI's
                // :app:lint checks feature and core code too.
                lint {
                    checkDependencies = true
                }
                // R8 from day one: a missing keep rule shows up in the first
                // release build of the feature that needs it, not months later.
                buildTypes {
                    getByName("release") {
                        isMinifyEnabled = true
                        isShrinkResources = true
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro",
                        )
                    }
                }
            }
            configureKotlin()

            dependencies {
                val bom = libs.findLibrary("androidx-compose-bom").get()
                add("implementation", platform(bom))
            }
        }
    }
}
