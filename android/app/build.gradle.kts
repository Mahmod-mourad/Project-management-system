plugins {
    alias(libs.plugins.projects.android.application)
}

android {
    namespace = "com.rafqio.projects"

    defaultConfig {
        applicationId = "com.rafqio.projects"
        versionCode = 1
        versionName = "0.1.0"
    }

    // The emulator reaches the host's localhost at 10.0.2.2. The prod URL is
    // not in the repo: pass -Pprojects.apiBaseUrl=https://host/api/v1/ for a
    // real release. The .invalid default can never reach a server by accident.
    buildTypes {
        getByName("debug") {
            buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:3001/api/v1/\"")
        }
        getByName("release") {
            val url = providers.gradleProperty("projects.apiBaseUrl").orElse("https://api.invalid/").get()
            require(Regex("""https://[A-Za-z0-9.-]+(:\d+)?(/[A-Za-z0-9._~/-]*)?/""").matches(url)) {
                "projects.apiBaseUrl must be an https URL ending in a slash, got: $url"
            }
            buildConfigField("String", "API_BASE_URL", "\"$url\"")
        }
    }
}

// The bundle is what goes to the store, so it may not carry the placeholder.
// assembleRelease still builds without a URL, which is how CI checks R8.
tasks.matching { it.name == "bundleRelease" }.configureEach {
    val url = providers.gradleProperty("projects.apiBaseUrl").orElse("")
    doFirst {
        require(url.get().endsWith("/api/v1/")) {
            "A store bundle needs -Pprojects.apiBaseUrl=https://host/api/v1/"
        }
    }
}

dependencies {
    implementation(project(":core:database"))
    implementation(project(":core:datastore"))
    implementation(project(":core:designsystem"))
    // Resolved here as okhttp-android (an AAR with its own R8 rules), not the
    // okhttp-jvm the module itself builds against, so lock and verify it here.
    implementation(project(":core:network"))
    implementation(project(":feature:auth"))
    implementation(project(":feature:dashboard"))
    implementation(project(":feature:notifications"))
    implementation(project(":feature:projects"))
    implementation(project(":feature:profile"))
    implementation(project(":feature:startup"))
    implementation(project(":feature:tasks"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
