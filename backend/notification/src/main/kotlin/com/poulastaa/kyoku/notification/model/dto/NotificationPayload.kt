package com.poulastaa.kyoku.notification.model.dto

enum class NotificationType {
    VERIFY_EMAIL,
    FORGOT_PASSWORD_OTP,
    WELCOME,
    WELCOME_BACK,
}

data class NotificationPayload(
    val type: NotificationType,
    val email: String,
    val username: String,
    val code: String? = null,
    val verificationUrl: String? = null,
)
