package com.rafqio.projects.core.common

/**
 * Every expected failure in the app, as one closed set. The ViewModel maps
 * each kind to a message with a `when` and no `else`, so adding a kind here
 * is a compile error everywhere it isn't handled yet.
 *
 * The first eight follow the server's status codes. [Offline] and [Timeout]
 * exist only on the client: the user needs different words for each.
 */
sealed interface AppError {
    /** 400 from the server's validation, or a client rule saying no. */
    data class Validation(
        val fields: Map<String, String>,
    ) : AppError

    /** 401: the session is gone, and the user has to log in again. */
    data object Unauthorized : AppError

    /** 403. */
    data object Forbidden : AppError

    /** 404. */
    data object NotFound : AppError

    /** 409, such as dates another booking just took. */
    data class Conflict(
        val reason: String?,
    ) : AppError

    /** 429. */
    data object RateLimited : AppError

    /** 502, 503, 504: a server or a service behind it is down. */
    data object ExternalFailure : AppError

    /** No route to the server. */
    data object Offline : AppError

    /** The server was reached but didn't answer in time. */
    data object Timeout : AppError

    /**
     * 500, a body that didn't parse, anything else. It holds no exception: a
     * parse error's message can carry the response body, token included. The
     * repository logs the cause's type and returns this.
     */
    data object Unexpected : AppError
}
