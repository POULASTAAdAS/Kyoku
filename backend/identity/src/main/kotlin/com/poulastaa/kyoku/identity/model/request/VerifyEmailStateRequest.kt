package com.poulastaa.kyoku.identity.model.request

import jakarta.validation.constraints.NotBlank

data class VerifyEmailStateRequest(
    @field:NotBlank
    val registrationId: String,

    @field:NotBlank
    val verificationNonce: String,
)
