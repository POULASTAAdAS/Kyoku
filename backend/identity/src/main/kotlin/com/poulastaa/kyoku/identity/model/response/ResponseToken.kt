package com.poulastaa.kyoku.identity.model.response

data class ResponseToken(
    val accessToken: String,
    val refreshToken: String,
)
