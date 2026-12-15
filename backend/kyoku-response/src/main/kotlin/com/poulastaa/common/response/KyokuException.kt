package com.poulastaa.common.response

open class KyokuException(
    val errorCode: ErrorCode,
    override val message: String,
    val type: MessageType = MessageType.ERROR,
    val fieldErrors: Map<String, String>? = null,
) : RuntimeException(message)
