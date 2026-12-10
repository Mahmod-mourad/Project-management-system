// Sign in: the screen a signed-out user sees, and the call that turns an
// email and password into a session.
plugins {
    alias(libs.plugins.projects.android.feature)
}

android {
    namespace = "com.rafqio.projects.feature.auth"
}

dependencies {
    testImplementation(project(":core:testing"))
}
