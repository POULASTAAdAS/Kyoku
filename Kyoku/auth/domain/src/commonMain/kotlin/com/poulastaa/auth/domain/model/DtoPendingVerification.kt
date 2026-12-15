package com.poulastaa.auth.domain.model

data class DtoPendingVerification(
    val registrationId: String,
    val verificationNonce: String,
    val message: String,
)
