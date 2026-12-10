// The last answer the server gave, kept so a screen shows it with no network.
plugins {
    alias(libs.plugins.projects.android.library)
    alias(libs.plugins.projects.hilt)
}

android {
    namespace = "com.rafqio.projects.core.database"
}

dependencies {
    api(project(":core:common"))
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
}
