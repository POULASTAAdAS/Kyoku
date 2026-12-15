package com.poulastaa.kyoku.identity.model.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class ChangePasswordRequest(
    @field:NotBlank(message = "Check your password")
    @field:Size(min = 8, max = 128, message = "Check your password")
    val currentPassword: String,

    @field:NotBlank(message = "Check your password")
    @field:Size(min = 8, max = 128, message = "Check your password")
    val newPassword: String,
)
