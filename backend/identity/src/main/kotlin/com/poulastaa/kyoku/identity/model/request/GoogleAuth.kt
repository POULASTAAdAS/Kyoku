package com.poulastaa.kyoku.identity.model.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class GoogleAuth(
    @field:NotBlank
    val idToken: String,

    @field:NotBlank
    @field:Size(min = 2, max = 4)
    val countryCode: String,
)
