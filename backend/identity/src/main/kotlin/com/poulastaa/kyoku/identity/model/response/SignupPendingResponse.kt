package com.poulastaa.kyoku.identity.model.response

data class SignupPendingResponse(
    val registrationId: String,
    val verificationNonce: String,
    val message: String,
)
