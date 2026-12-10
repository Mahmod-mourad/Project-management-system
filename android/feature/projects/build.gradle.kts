plugins {
    alias(libs.plugins.projects.android.feature)
}

android {
    namespace = "com.rafqio.projects.feature.projects"
}

dependencies {
    implementation(project(":core:database"))
    testImplementation(project(":core:testing"))
}
