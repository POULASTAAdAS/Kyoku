package com.poulastaa.kyoku.identity.model.response

data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val user: ResponseUser,
)
