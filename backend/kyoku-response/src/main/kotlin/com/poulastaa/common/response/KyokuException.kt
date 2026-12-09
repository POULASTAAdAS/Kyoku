package com.poulastaa.common.response

open class KyokuException(
    val errorCode: ErrorCode,
    override val message: String,
    val fieldErrors: Map<String, String>? = null,
) : RuntimeException(message)
