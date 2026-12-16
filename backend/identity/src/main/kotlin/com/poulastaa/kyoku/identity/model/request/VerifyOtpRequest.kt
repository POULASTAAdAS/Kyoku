package com.poulastaa.kyoku.identity.model.request

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class VerifyOtpRequest(
    @field:NotBlank(message = "Check your email")
    @field:Email(message = "Check your email")
    val email: String,

    @field:NotBlank(message = "Incorrect code")
    @field:Size(min = 5, max = 5, message = "Incorrect code")
    val otp: String,
)
