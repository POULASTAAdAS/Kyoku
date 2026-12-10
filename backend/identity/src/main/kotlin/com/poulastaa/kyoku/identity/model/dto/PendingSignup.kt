package com.poulastaa.kyoku.identity.model.dto

import java.time.LocalDate

data class PendingSignup(
    val registrationId: String,
    val email: String,
    val username: String,
    val displayName: String,
    val passwordHash: String,
    val countryCode: String,
    val birthDate: LocalDate? = null,
    val nonceHash: String,
    val verified: Boolean = false,
    val isLogin: Boolean = false,
)
