package com.poulastaa.auth.network.model

import kotlinx.serialization.Serializable

@Serializable
data class GoogleAuthRequest(
    val idToken: String,
    val countryCode: String,
)
