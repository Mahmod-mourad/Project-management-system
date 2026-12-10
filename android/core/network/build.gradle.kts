// The one HTTP stack: OkHttp with real timeouts, Retrofit with
// kotlinx.serialization, and the one place an HTTP failure becomes an
// AppError. Pure Kotlin, so MockWebServer tests run on the plain JVM.
plugins {
    alias(libs.plugins.projects.jvm.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.projects.hilt)
}

dependencies {
    api(project(":core:common"))
    // api: createRetrofit's signature takes OkHttp types, and each feature's
    // data/ declares its own Retrofit interface. Konsist keeps both in data/.
    api(libs.okhttp)
    api(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
}
