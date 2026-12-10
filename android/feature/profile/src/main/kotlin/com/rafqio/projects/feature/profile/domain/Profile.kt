package com.rafqio.projects.feature.profile.domain

internal data class Profile(
    val email: String,
    val role: String,
    val fullName: String,
    val phone: String,
    val department: String,
) {
    // Personal data: never in a log or a crash report.
    override fun toString() = "Profile(role=$role)"
}

internal data class Organisation(
    val name: String,
    val members: Int,
    val projects: Int,
    val tasks: Int,
)

/** What a person may change about themselves. Email and role are the administrator's. */
internal data class ProfileEdit(
    val fullName: String,
    val phone: String,
    val department: String,
) {
    override fun toString() = "ProfileEdit"
}
