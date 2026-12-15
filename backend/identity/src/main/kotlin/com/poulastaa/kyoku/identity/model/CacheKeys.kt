package com.poulastaa.kyoku.identity.model

import com.poulastaa.kyoku.identity.utils.UserId

object CacheKeys {
    private const val PREFIX = "id:"

    fun userProfile(userId: UserId): String = "${PREFIX}user:$userId"
    fun pendingSignup(registrationId: String): String = "${PREFIX}signup:$registrationId"
    fun verifyEmailToken(tokenHash: String): String = "${PREFIX}verify-email:$tokenHash"
    fun verifyEmailUsedToken(tokenHash: String): String = "${PREFIX}verify-email-used:$tokenHash"
    fun forgotPasswordOtp(email: String): String = "${PREFIX}otp:${email.lowercase()}"
    fun forgotPasswordAttempts(email: String): String = "${PREFIX}otp-attempts:${email.lowercase()}"
    fun passwordResetToken(tokenHash: String): String = "${PREFIX}reset-token:$tokenHash"
}
