package com.poulastaa.kyoku.identity.model.response

import java.time.LocalDate

data class ResponseUser(
    val id: String,
    val email: String,
    val username: String,
    val displayName: String,
    val profileUrl: String?,
    val birthDate: LocalDate?,
    val countryCode: String,
)
