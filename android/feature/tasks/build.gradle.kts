// The signed-in person's tasks, with a Room cache so the last list shows with
// no network.
plugins {
    alias(libs.plugins.projects.android.feature)
}

android {
    namespace = "com.rafqio.projects.feature.tasks"
}

dependencies {
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    testImplementation(project(":core:testing"))
}
