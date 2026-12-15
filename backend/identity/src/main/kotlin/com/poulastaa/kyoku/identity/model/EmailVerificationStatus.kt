package com.poulastaa.kyoku.identity.model

enum class EmailVerificationStatus {
    VALID,
    TOKEN_ALREADY_USED,
    TOKEN_EXPIRED,
    USER_NOT_FOUND,
}
