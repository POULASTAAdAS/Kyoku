package com.poulastaa.common.network.model

import kotlinx.serialization.Serializable

/**
 * Error response body returned by the backend on non-2xx responses.
 *
 * [code] is the backend `ErrorCode` name (e.g. `UNAUTHORIZED`, `VALIDATION_FAILED`),
 * [message] is a human-readable error message, and [errors] optionally carries field-level
 * validation errors.
 */
@Serializable
data class ApiErrorResponse(
    val code: String,
    val message: String? = null,
    val errors: Map<String, String>? = null,
)
