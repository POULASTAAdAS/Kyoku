package com.poulastaa.auth.network.model

import com.poulastaa.auth.domain.model.DtoAuthResponse
import com.poulastaa.common.domain.model.DtoTokens
import kotlinx.serialization.Serializable

@Serializable
data class GoogleAuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val user: AuthUserResponse,
) {
    fun toDto() = DtoAuthResponse(
        user = user.toDto(),
        tokens = DtoTokens(
            accessToken = accessToken,
            refreshToken = refreshToken,
        ),
    )
}
