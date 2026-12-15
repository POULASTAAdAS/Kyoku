package com.poulastaa.common.network.model

import com.poulastaa.common.domain.model.DtoMessageResponse
import com.poulastaa.common.domain.result.MessageType
import kotlinx.serialization.Serializable

@Serializable
enum class ApiMessageType {
    ERROR,
    SUCCESS,
    INFO,
}

fun ApiMessageType.toDomain(): MessageType = when (this) {
    ApiMessageType.ERROR -> MessageType.ERROR
    ApiMessageType.SUCCESS -> MessageType.SUCCESS
    ApiMessageType.INFO -> MessageType.INFO
}

/**
 * Generic message response body returned by backend endpoints on 2xx responses.
 */
@Serializable
data class ApiMessageResponse(
    val message: String = "",
    val type: ApiMessageType = ApiMessageType.SUCCESS,
) {
    fun toDto() = DtoMessageResponse(
        message = message,
        type = type.toDomain(),
    )
}

/**
 * Error response body returned by the backend on non-2xx responses.
 *
 * [code] is the backend `ErrorCode` name (e.g. `UNAUTHORIZED`, `VALIDATION_FAILED`),
 * [message] is a human-readable error message, [type] indicates the snackbar/message severity,
 * and [errors] optionally carries field-level validation errors.
 */
@Serializable
data class ApiErrorResponse(
    val code: String,
    val message: String? = null,
    val type: ApiMessageType = ApiMessageType.ERROR,
    val errors: Map<String, String>? = null,
)
