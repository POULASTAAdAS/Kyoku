package com.poulastaa.kyoku.identity.model.request

import jakarta.validation.constraints.Size
import java.time.LocalDate

data class UpdateProfileRequest(
    @field:Size(min = 1, max = 100)
    val displayName: String? = null,

    @field:Size(min = 3, max = 64)
    val username: String? = null,

    val birthDate: LocalDate? = null,

    @field:Size(min = 2, max = 4)
    val countryCode: String? = null,
)
