// The signed-in person's own account: profile, organisation, password,
// account deletion, and signing out.
plugins {
    alias(libs.plugins.projects.android.feature)
}

android {
    namespace = "com.rafqio.projects.feature.profile"
}

dependencies {
    testImplementation(project(":core:testing"))
}
