// Test doubles shared by the feature modules. Only ever a testImplementation.
plugins {
    alias(libs.plugins.projects.jvm.library)
}

dependencies {
    api(project(":core:common"))
}
