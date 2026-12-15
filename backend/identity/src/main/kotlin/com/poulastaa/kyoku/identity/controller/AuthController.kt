package com.poulastaa.kyoku.identity.controller

import com.poulastaa.common.response.ErrorCode
import com.poulastaa.common.response.KyokuException
import com.poulastaa.kyoku.identity.config.IdentityProperties
import com.poulastaa.kyoku.identity.model.EmailVerificationStatus
import com.poulastaa.kyoku.identity.model.Endpoints
import com.poulastaa.kyoku.identity.model.request.ChangePasswordRequest
import com.poulastaa.kyoku.identity.model.request.EmailSignIn
import com.poulastaa.kyoku.identity.model.request.EmailSignUp
import com.poulastaa.kyoku.identity.model.request.ForgotPasswordRequest
import com.poulastaa.kyoku.identity.model.request.GoogleAuth
import com.poulastaa.kyoku.identity.model.request.LogoutRequest
import com.poulastaa.kyoku.identity.model.request.RefreshTokenRequest
import com.poulastaa.kyoku.identity.model.request.ResetPasswordRequest
import com.poulastaa.kyoku.identity.model.request.VerifyEmailStateRequest
import com.poulastaa.kyoku.identity.model.request.VerifyOtpRequest
import com.poulastaa.kyoku.identity.model.response.AuthResponse
import com.poulastaa.common.response.MessageResponse
import com.poulastaa.kyoku.identity.model.response.ResponseToken
import com.poulastaa.kyoku.identity.model.response.SignupPendingResponse
import com.poulastaa.kyoku.identity.model.response.VerifyOtpResponse
import com.poulastaa.kyoku.identity.service.AuthService
import com.poulastaa.kyoku.identity.utils.UserId
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.util.UUID

@RestController
class AuthController(
    private val service: AuthService,
    private val properties: IdentityProperties,
) {
    // --- Public routes ---
    @PostMapping(Endpoints.EMAIL_SIGN_IN)
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun emailLogIn(
        @Valid @RequestBody req: EmailSignIn,
    ): SignupPendingResponse = service.processEmailSignIn(req)

    @PostMapping(Endpoints.EMAIL_SIGN_UP)
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun emailCreateAccount(
        @Valid @RequestBody req: EmailSignUp,
    ): SignupPendingResponse = service.processEmailSignUp(req)

    @GetMapping(Endpoints.VERIFY_EMAIL)
    fun verifyEmail(
        @RequestParam token: String,
    ): ResponseEntity<Void> {
        val fileName = when (service.verifyEmail(token)) {
            EmailVerificationStatus.VALID -> "EmailVerificationSuccess.html"
            EmailVerificationStatus.TOKEN_ALREADY_USED -> "LinkAlreadyUsed.html"
            EmailVerificationStatus.TOKEN_EXPIRED -> "LinkExpired.html"
            EmailVerificationStatus.USER_NOT_FOUND -> "UserNotFound.html"
        }

        val staticBaseUrl = "${properties.minio.publicBaseUrl.removeSuffix("/")}/static"
        return ResponseEntity.status(HttpStatus.TEMPORARY_REDIRECT)
            .location(URI.create("$staticBaseUrl/$fileName"))
            .build()
    }

    @PostMapping(Endpoints.VERIFY_EMAIL_STATE)
    fun checkVerificationStatus(
        @Valid @RequestBody req: VerifyEmailStateRequest,
    ): AuthResponse = service.checkVerifyEmailState(req)

    @PostMapping(Endpoints.GOOGLE_AUTH)
    fun googleAuth(
        @Valid @RequestBody req: GoogleAuth,
    ): AuthResponse = service.processGoogleAuth(req)

    @PostMapping(Endpoints.REFRESH_TOKEN)
    fun refreshToken(
        @Valid @RequestBody req: RefreshTokenRequest,
    ): ResponseToken = service.refreshToken(req)

    @PostMapping(Endpoints.FORGOT_PASSWORD)
    fun forgotPassword(
        @Valid @RequestBody req: ForgotPasswordRequest,
    ): MessageResponse = service.forgotPassword(req)

    @PostMapping(Endpoints.VERIFY_FORGOT_PASSWORD_OTP)
    fun verifyForgotPasswordOtp(
        @Valid @RequestBody req: VerifyOtpRequest,
    ): VerifyOtpResponse = service.verifyForgotPasswordOtp(req)

    @PostMapping(Endpoints.RESET_PASSWORD)
    fun resetPassword(
        @Valid @RequestBody req: ResetPasswordRequest,
    ): MessageResponse = service.resetPassword(req)

    // --- Protected routes (X-User-Id injected by gateway) ---
    @PostMapping(Endpoints.LOGOUT)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(
        @RequestHeader("X-User-Id") rawUserId: String,
        @Valid @RequestBody req: LogoutRequest,
    ) {
        service.logout(parseUserId(rawUserId), req)
    }

    @PostMapping(Endpoints.CHANGE_PASSWORD)
    fun changePassword(
        @RequestHeader("X-User-Id") rawUserId: String,
        @Valid @RequestBody req: ChangePasswordRequest,
    ): MessageResponse =
        service.changePassword(parseUserId(rawUserId), req)

    private fun parseUserId(raw: String): UserId = try {
        UUID.fromString(raw)
    } catch (_: IllegalArgumentException) {
        throw KyokuException(ErrorCode.UNAUTHORIZED, "Invalid user identity header.")
    }
}
