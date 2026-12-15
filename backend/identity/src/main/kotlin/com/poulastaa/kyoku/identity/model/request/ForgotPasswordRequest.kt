package com.poulastaa.kyoku.identity.model.request

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank

data class ForgotPasswordRequest(
    @field:NotBlank(message = "Check your email")
    @field:Email(message = "Check your email")
    val email: String,
)
