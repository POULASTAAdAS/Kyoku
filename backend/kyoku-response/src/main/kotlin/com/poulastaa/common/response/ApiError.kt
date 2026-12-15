package com.poulastaa.common.response

import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ApiError(
    val code: String,
    val message: String,
    val type: MessageType = MessageType.ERROR,
    val errors: Map<String, String>? = null,
)
