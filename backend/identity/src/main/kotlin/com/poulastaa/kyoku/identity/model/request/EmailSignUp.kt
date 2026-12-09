package com.poulastaa.kyoku.identity.model.request

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDate

data class EmailSignUp(
    @field:NotBlank
    @field:Email
    val email: String,

    @field:NotBlank
    @field:Size(min = 3, max = 64)
    val username: String,

    @field:NotBlank
    @field:Size(min = 1, max = 100)
    val displayName: String,

    @field:NotBlank
    @field:Size(min = 8, max = 128)
    val password: String,

    @field:NotBlank
    @field:Size(min = 2, max = 4)
    val countryCode: String,

    val birthDate: LocalDate? = null,
)
