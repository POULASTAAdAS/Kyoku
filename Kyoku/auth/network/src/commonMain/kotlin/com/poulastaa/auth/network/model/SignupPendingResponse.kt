package com.poulastaa.auth.network.model

import com.poulastaa.auth.domain.model.DtoPendingVerification
import kotlinx.serialization.Serializable

@Serializable
data class SignupPendingResponse(
    val registrationId: String,
    val verificationNonce: String,
    val message: String,
) {
    fun toDto() = DtoPendingVerification(
        registrationId = registrationId,
        verificationNonce = verificationNonce,
        message = message,
    )
}
