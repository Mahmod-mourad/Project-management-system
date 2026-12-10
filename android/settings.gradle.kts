// Each group comes from exactly one repository (exclusiveContent), so a
// package published to Maven Central under an androidx or com.android name
// can never stand in for Google's (dependency confusion).
pluginManagement {
    includeBuild("build-logic")
    repositories {
        exclusiveContent {
            forRepository { google() }
            // Google's groups. Kept in step with dependencyResolutionManagement below.
            filter {
                includeGroupByRegex("androidx\\..*")
                includeGroupByRegex("com\\.android(\\..*)?")
                includeGroupByRegex("com\\.google\\.android\\..*")
                includeGroupByRegex("com\\.google\\.testing\\.platform")
                includeGroup("com.google.prefab")
            }
        }
        exclusiveContent {
            forRepository { gradlePluginPortal() }
            filter { includeGroupByRegex("org\\.jlleitschuh\\.gradle.*") }
        }
        mavenCentral()
    }
}

dependencyResolutionManagement {
    // Modules can't add their own repositories.
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        exclusiveContent {
            forRepository { google() }
            filter {
                includeGroupByRegex("androidx\\..*")
                includeGroupByRegex("com\\.android(\\..*)?")
                includeGroupByRegex("com\\.google\\.android\\..*")
                includeGroupByRegex("com\\.google\\.testing\\.platform")
                includeGroup("com.google.prefab")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "rafqio-projects-android"

include(":app")
include(":core:common")
include(":core:database")
include(":core:datastore")
include(":core:designsystem")
include(":core:network")
include(":core:testing")
include(":feature:auth")
include(":feature:dashboard")
include(":feature:notifications")
include(":feature:profile")
include(":feature:projects")
include(":feature:startup")
include(":feature:tasks")
include(":konsist-test")
