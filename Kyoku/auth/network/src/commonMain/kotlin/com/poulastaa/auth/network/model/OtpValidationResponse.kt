package com.poulastaa.auth.network.model

import com.poulastaa.auth.domain.model.DtoOtpValidationResponse
import com.poulastaa.auth.domain.model.DtoOtpValidationStatus
import kotlinx.serialization.Serializable

@Serializable
data class OtpValidationResponse(
    val resetToken: String = "",
) {
    fun toDto() = DtoOtpValidationResponse(
        status = DtoOtpValidationStatus.VALID,
        token = resetToken,
    )
}
