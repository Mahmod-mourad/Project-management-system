package com.rafqio.projects.core.network

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownServiceException
import java.util.logging.Logger
import javax.net.ssl.SSLException

/** The logger an unexpected failure is reported to. On Android it reaches logcat. */
internal const val API_CALL_LOGGER = "com.rafqio.projects.core.network.ApiCall"

private val log = Logger.getLogger(API_CALL_LOGGER)

/**
 * Runs one API call and turns its expected failures into an [AppError].
 * Repositories wrap every Retrofit call in this, so this is the app's only
 * `try` around HTTP.
 *
 * It catches the three kinds a call can fail with and nothing broader, so a
 * cancelled coroutine's CancellationException, and any real bug, still
 * propagate. An endpoint that answers 204 must be declared to return Unit:
 * declared with a body type, Retrofit throws, and that bug is not caught.
 *
 * An [AppError.Unexpected] is logged with the exception's type or the HTTP
 * status, never the message: a parse error's message can hold the body, and
 * on login the body holds the token.
 */
suspend fun <T> apiCall(block: suspend () -> T): Result<T, AppError> =
    try {
        Result.Success(block())
    } catch (e: HttpException) {
        val error = appErrorFor(e.code())
        if (error == AppError.Unexpected) log.warning("API call failed: HTTP ${e.code()}")
        Result.Failure(error)
    } catch (_: SocketTimeoutException) {
        // Must come before IOException, which it extends.
        Result.Failure(AppError.Timeout)
    } catch (e: UnknownServiceException) {
        // Cleartext refused by the network security config: an app bug.
        unexpected(e)
    } catch (e: SSLException) {
        // A bad certificate. The network is fine, so not Offline.
        unexpected(e)
    } catch (_: IOException) {
        Result.Failure(AppError.Offline)
    } catch (e: SerializationException) {
        unexpected(e)
    }

private fun unexpected(cause: Exception): Result<Nothing, AppError> {
    log.warning("API call failed: ${cause.javaClass.name}")
    return Result.Failure(AppError.Unexpected)
}

@Suppress("MagicNumber") // HTTP status codes are their own names.
internal fun appErrorFor(status: Int): AppError =
    when (status) {
        // Nest answers 400 for a failed DTO validation (a list of sentences,
        // not a map of fields) and for many business rules. Fields stay empty
        // until the first form screen decides how to show them.
        400 -> AppError.Validation(emptyMap())
        401 -> AppError.Unauthorized
        403 -> AppError.Forbidden
        404 -> AppError.NotFound
        409 -> AppError.Conflict(reason = null)
        429 -> AppError.RateLimited
        502, 503, 504 -> AppError.ExternalFailure
        else -> AppError.Unexpected
    }
