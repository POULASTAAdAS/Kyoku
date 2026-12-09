package com.poulastaa.kyoku.identity.model.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class ChangePasswordRequest(
    @field:NotBlank
    @field:Size(min = 8, max = 128)
    val currentPassword: String,

    @field:NotBlank
    @field:Size(min = 8, max = 128)
    val newPassword: String,
)
