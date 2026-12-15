package com.poulastaa.common.domain.result

/**
 * Marker for typed errors used by [AppResult].
 */
interface Error

/**
 * Typed errors that can come from HTTP/API work.
 *
 * [message] is a short user-facing fallback. Backend responses may still provide a more specific
 * message through [ErrorResponse.message], but UI code can use the enum message when it wants a
 * stable local string.
 */
interface ApiError : Error {
    val message: String

    /**
     * Shared API failures that can happen for any endpoint.
     */
    enum class Network(override val message: String) : ApiError {
        NO_INTERNET("You're offline"),
        SERVER_ERROR("Oops! Something went wrong."),
        NOT_FOUND("Couldn't find that"),
        SERIALISATION("Couldn't read response"),
        UNAUTHORIZED("Please sign in again"),
        RATE_LIMITED("Too many requests. Please try again later."),
        SOMETHING_WENT_WRONG("Something went wrong."),
    }

    /**
     * Playlist endpoint failures.
     */
    enum class Playlist(override val message: String) : ApiError {
        PLAYLIST_ALREADY_IMPORTED("Playlist already imported"),
    }
}

/**
 * Typed errors from local persistence or other non-HTTP data sources.
 */
interface DataError : Error {
    enum class General : DataError {
        NOT_ENOUGH_SPACE,
        SOMETHING_WENT_WRONG,
    }
}

/**
 * Wraps an [ApiError] in the common error response shape.
 *
 * If no explicit [message] is supplied, the enum's user-facing [ApiError.message] is used.
 */
fun ApiError.toErrorResponse(
    message: String? = null,
    code: Int = -1,
    type: MessageType = MessageType.ERROR,
    fieldErrors: Map<String, String> = emptyMap(),
) = ErrorResponse(this, code, message ?: this.message, type, fieldErrors)
