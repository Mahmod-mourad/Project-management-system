package com.rafqio.projects.core.common

/** The most rows the server gives in one answer. */
private const val SERVER_MAX = 100

data class Rows<out T>(
    val rows: List<T>,
    val hasMore: Boolean,
)

/**
 * The first [wanted] rows, in as many requests as the server's limit needs. A
 * refresh asks for as many as are already on screen, so it can't shorten the
 * list someone has scrolled through.
 */
suspend fun <T> fetchRows(
    wanted: Int,
    page: suspend (limit: Int, offset: Int) -> Result<List<T>, AppError>,
): Result<Rows<T>, AppError> {
    val rows = mutableListOf<T>()
    var failure: Result.Failure<AppError>? = null
    var full = true
    while (failure == null && full && rows.size < wanted) {
        val limit = minOf(SERVER_MAX, wanted - rows.size)
        when (val answer = page(limit, rows.size)) {
            is Result.Success -> {
                rows += answer.value
                full = answer.value.size == limit
            }
            is Result.Failure -> failure = answer
        }
    }
    return failure ?: Result.Success(Rows(rows, full))
}

/** [saved] rows rounded up to whole pages, and never less than one page. */
fun wholePages(
    saved: Int,
    pageSize: Int,
): Int = maxOf(1, (saved + pageSize - 1) / pageSize) * pageSize
