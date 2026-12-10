// What happens once when the app starts: the force-update check, and a fresh
// token for a session that is more than a day old.
plugins {
    alias(libs.plugins.projects.android.feature)
}

android {
    namespace = "com.rafqio.projects.feature.startup"
}

dependencies {
    testImplementation(project(":core:testing"))
}
