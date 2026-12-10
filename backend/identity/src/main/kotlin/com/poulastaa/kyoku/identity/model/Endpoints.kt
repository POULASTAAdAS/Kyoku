package com.poulastaa.kyoku.identity.model

object Endpoints {
    private const val API = "/api"
    private const val VERSION = "v1"
    private const val SERVICE = "identity"
    private const val BASE = "$API/$VERSION/$SERVICE"
    private const val AUTH = "$BASE/auth"

    const val JWKS = "/.well-known/jwks.json"

    // Public auth routes
    const val EMAIL_SIGN_IN = "$AUTH/login"
    const val EMAIL_SIGN_UP = "$AUTH/signup"
    const val VERIFY_EMAIL = "$AUTH/verify-email"
    const val VERIFY_EMAIL_STATE = "$AUTH/verify-email/state"
    const val GOOGLE_AUTH = "$AUTH/google"
    const val REFRESH_TOKEN = "$AUTH/refresh"
    const val FORGOT_PASSWORD = "$AUTH/forgot-password"
    const val VERIFY_FORGOT_PASSWORD_OTP = "$AUTH/forgot-password/verify-otp"
    const val RESET_PASSWORD = "$AUTH/reset-password"

    // Protected auth routes
    const val LOGOUT = "$AUTH/logout"
    const val CHANGE_PASSWORD = "$AUTH/change-password"

    // Protected user routes
    const val USER_ME = "$BASE/me"
    const val USER_PROFILE = "$BASE/profile"
    const val USER_AVATAR_UPLOAD_URL = "$BASE/me/avatar/upload-url"
}
