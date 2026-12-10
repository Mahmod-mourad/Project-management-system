import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.PathSensitivity
import org.gradle.kotlin.dsl.register

/**
 * ktlint (through its Gradle plugin) and detekt (through its CLI) on every
 * module, with config/detekt/detekt.yml. The Stop hook and CI call the same
 * two task names: `detekt` and `ktlintCheck`.
 *
 * Why the detekt CLI and not its Gradle plugin: the stable plugin (1.23)
 * reads Android source sets through APIs AGP 9 removed, and it shares the
 * build's Kotlin. The CLI runs in its own classpath, pinned to the Kotlin it
 * was built with. Switch to the plugin when detekt 2 is stable.
 */
class QualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jlleitschuh.gradle.ktlint")
            registerDetekt()
        }
    }

    private fun Project.registerDetekt() {
        val detektKotlin = libs.findVersion("detektKotlin").get().requiredVersion
        val cli = configurations.register("detektCli") {
            isCanBeConsumed = false
            isCanBeResolved = true
            resolutionStrategy.eachDependency {
                if (requested.group == "org.jetbrains.kotlin") useVersion(detektKotlin)
            }
        }
        dependencies.add("detektCli", libs.findLibrary("detekt-cli").get())

        val config = rootProject.layout.projectDirectory.file("config/detekt/detekt.yml")
        val sources = layout.projectDirectory.dir("src")
        val report = layout.buildDirectory.file("reports/detekt/detekt.txt")

        val detekt = tasks.register<JavaExec>("detekt") {
            group = "verification"
            description = "Runs detekt with config/detekt/detekt.yml (ADR 004 size limits)."
            classpath = cli.get()
            mainClass.set("io.gitlab.arturbosch.detekt.cli.Main")
            inputs.files(fileTree(sources)).withPathSensitivity(PathSensitivity.RELATIVE)
            inputs.file(config).withPathSensitivity(PathSensitivity.RELATIVE)
            outputs.file(report)
            val sourceDir = sources.asFile
            onlyIf { sourceDir.exists() }
            argumentProviders.add {
                listOf(
                    "--input", sourceDir.absolutePath,
                    "--config", config.asFile.absolutePath,
                    "--build-upon-default-config",
                    "--report", "txt:${report.get().asFile.absolutePath}",
                )
            }
        }
        pluginManager.withPlugin("base") { tasks.named("check") { dependsOn(detekt) } }
    }
}
