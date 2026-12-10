package com.rafqio.projects.feature.health.domain

/** What the server said about itself. */
internal enum class ServerStatus {
    Up,

    /** It answered, but not with "ok". */
    Degraded,
}
