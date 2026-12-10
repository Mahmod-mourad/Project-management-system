// The app's look: color, spacing, shape, and motion tokens taken from the web
// app's theme, and ProjectsTheme, which every screen is drawn inside.
plugins {
    alias(libs.plugins.projects.android.compose)
}

android {
    namespace = "com.rafqio.projects.core.designsystem"
}

dependencies {
    // api: SubmitArea takes a FormStatus.
    api(project(":core:common"))
}
