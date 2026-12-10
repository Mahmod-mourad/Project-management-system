// The layer rules from CLAUDE.md, run as plain JUnit tests over every
// module's source. No production code lives here.
plugins {
    alias(libs.plugins.projects.jvm.library)
}

dependencies {
    testImplementation(libs.konsist)
}

tasks.withType<Test>().configureEach {
    // Konsist reads source files, not classes: rerun when any module's code
    // changes, not only this module's.
    inputs
        .files(
            fileTree(rootDir) {
                include("**/src/**/*.kt")
                exclude("**/build/**", "konsist-test/**", "build-logic/**")
            },
        ).withPathSensitivity(PathSensitivity.RELATIVE)
}
