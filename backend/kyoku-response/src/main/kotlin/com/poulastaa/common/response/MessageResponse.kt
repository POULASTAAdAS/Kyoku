package com.poulastaa.common.response

data class MessageResponse(
    val message: String,
    val type: MessageType = MessageType.SUCCESS,
)
