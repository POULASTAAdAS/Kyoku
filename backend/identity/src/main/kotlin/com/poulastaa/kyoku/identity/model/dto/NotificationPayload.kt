package com.poulastaa.kyoku.identity.model.dto

enum class NotificationType {
    VERIFY_EMAIL,
    FORGOT_PASSWORD_OTP,
    WELCOME,
}

data class NotificationPayload(
    val type: NotificationType,
    val email: String,
    val username: String,
    val code: String? = null,
    // TODO [Step 6 - Notification]: Mint email-verification token inside identity and pass verificationToken/verificationUrl in RabbitMQ NotificationPayload once notification drops JWTService.
    val verificationUrl: String? = null,
)
