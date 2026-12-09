package com.poulastaa.kyoku.identity.model.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class ResetPasswordRequest(
    @field:NotBlank
    val resetToken: String,

    @field:NotBlank
    @field:Size(min = 8, max = 128)
    val newPassword: String,
)
