package com.poulastaa.common.network

data object ApiEndpoints {
    private const val API = "api"
    private const val VERSION = "v1"

    private const val SERVICE_IDENTITY = "identity"
    private const val SERVICE_LIBRARY = "library"

    private const val PREFIX_AUTH = "/$API/$VERSION/$SERVICE_IDENTITY/auth"
    private const val PREFIX_PLAYLIST = "/$API/$VERSION/$SERVICE_LIBRARY/playlists"

    data object Auth {
        const val SIGN_IN = "$PREFIX_AUTH/login"
        const val SIGN_UP = "$PREFIX_AUTH/signup"
        const val GOOGLE_AUTH = "$PREFIX_AUTH/google"
        const val CHECK_VERIFICATION_MAIL_STATE = "$PREFIX_AUTH/verify-email/state"

        const val FORGOT_PASSWORD = "$PREFIX_AUTH/forgot-password"
        const val VALIDATE_PASSWORD_OTP = "$PREFIX_AUTH/forgot-password/verify-otp"
        const val RESET_PASSWORD = "$PREFIX_AUTH/reset-password"
    }

    data object Setup {
        const val IMPORT_PLAYLIST = "$PREFIX_PLAYLIST/import"
        const val GET_PLAYLISTS = PREFIX_PLAYLIST
        fun getPlaylist(id: String) = "$PREFIX_PLAYLIST/$id"
    }
}
