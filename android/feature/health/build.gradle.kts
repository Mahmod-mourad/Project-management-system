// The /health check: the first feature through all five layers, and the
// screen the app opens on until there is a home screen.
plugins {
    alias(libs.plugins.projects.android.feature)
}

android {
    namespace = "com.rafqio.projects.feature.health"
}
