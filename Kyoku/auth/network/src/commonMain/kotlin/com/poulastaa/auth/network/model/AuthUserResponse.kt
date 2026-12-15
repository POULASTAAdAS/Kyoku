package com.poulastaa.auth.network.model

import com.poulastaa.common.domain.model.DtoUser
import kotlinx.serialization.Serializable

@Serializable
data class AuthUserResponse(
    val id: String = "",
    val email: String = "",
    val username: String = "",
    val displayName: String = "",
    val profileUrl: String? = null,
    val birthDate: String? = null,
    val countryCode: String = "",
) {
    fun toDto(isNewUser: Boolean = false) = DtoUser(
        userId = id.toLongOrNull() ?: 0L,
        username = username,
        email = email,
        profilePictureUrl = profileUrl,
        isNewUser = isNewUser,
    )
}
