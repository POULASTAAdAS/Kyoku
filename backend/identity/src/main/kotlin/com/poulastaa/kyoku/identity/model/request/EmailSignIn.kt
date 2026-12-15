package com.poulastaa.kyoku.identity.model.request

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class EmailSignIn(
    @field:NotBlank(message = "Check your email")
    @field:Email(message = "Check your email")
    val email: String,

    @field:NotBlank(message = "Check your password")
    @field:Size(min = 8, max = 128, message = "Check your password")
    val password: String,
)
