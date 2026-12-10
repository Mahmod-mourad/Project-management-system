// Result, AppError, and the session contract: what every layer shares. Pure
// Kotlin, no Android, so it builds and tests on the plain JVM.
plugins {
    alias(libs.plugins.projects.jvm.library)
}

dependencies {
    // api: SessionRepository exposes a StateFlow.
    api(libs.kotlinx.coroutines.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
