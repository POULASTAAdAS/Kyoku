package com.poulastaa.common.domain.model

import com.poulastaa.common.domain.result.MessageType

data class DtoMessageResponse(
    val message: String,
    val type: MessageType = MessageType.SUCCESS,
)
