package com.poulastaa.auth.network.model

import kotlinx.serialization.Serializable

@Serializable
data class VerifyEmailStateRequest(
    val registrationId: String,
    val verificationNonce: String,
)
