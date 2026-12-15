package com.poulastaa.auth.network.model

import kotlinx.serialization.Serializable

/**
 * Success payload of the reset-password route (`MessageResponse`).
 * Every failure arrives as an [com.poulastaa.common.network.model.ApiErrorResponse] and is mapped
 * to [com.poulastaa.common.domain.result.ApiError].
 */
@Serializable
data class ResetPasswordResponse(
    val message: String = "",
)
