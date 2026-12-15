package com.poulastaa.kyoku.identity.model.request

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDate

data class EmailSignUp(
    @field:NotBlank(message = "Check your email")
    @field:Email(message = "Check your email")
    val email: String,

    @field:NotBlank(message = "Username is required.")
    @field:Size(min = 3, max = 64, message = "Username must be between 3 and 64 characters.")
    val username: String,

    @field:NotBlank(message = "Check your password")
    @field:Size(min = 8, max = 128, message = "Check your password")
    val password: String,

    @field:NotBlank(message = "Country code is required.")
    @field:Size(min = 2, max = 4, message = "Country code is invalid.")
    val countryCode: String,

    val birthDate: LocalDate? = null,
)
