package com.poulastaa.kyoku.identity.service

import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier
import com.poulastaa.common.response.ErrorCode
import com.poulastaa.common.response.KyokuException
import com.poulastaa.common.response.MessageResponse
import com.poulastaa.common.response.MessageType
import com.poulastaa.kyoku.identity.config.IdentityProperties
import com.poulastaa.kyoku.identity.model.EmailVerificationStatus
import com.poulastaa.kyoku.identity.model.dto.DtoUser
import com.poulastaa.kyoku.identity.model.dto.NotificationPayload
import com.poulastaa.kyoku.identity.model.dto.NotificationType
import com.poulastaa.kyoku.identity.model.dto.PendingSignup
import com.poulastaa.kyoku.identity.model.dto.UserType
import com.poulastaa.kyoku.identity.utils.toResponseUser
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
import com.poulastaa.kyoku.identity.model.response.ResponseToken
import com.poulastaa.kyoku.identity.model.response.SignupPendingResponse
import com.poulastaa.kyoku.identity.model.response.VerifyOtpResponse
import com.poulastaa.kyoku.identity.utils.DebugUtils
import com.poulastaa.kyoku.identity.utils.UserId
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.UUID

@Service
class AuthService(
    private val databaseService: DatabaseService,
    private val cacheService: CacheService,
    private val jwtService: JWTService,
    private val notificationService: NotificationService,
    private val passwordEncoder: PasswordEncoder,
    private val googleIdTokenVerifier: GoogleIdTokenVerifier,
    private val properties: IdentityProperties,
) {
    private val secureRandom = SecureRandom()

    /**
     * Email sign-in follows the same verification-link flow as signup:
     * 1. Verifies email + password against USER DB.
     * 2. Stores a pending login session in Redis with a server-generated (registrationId, verificationNonce)
     *    and sends a VERIFY_EMAIL link to the user's inbox.
     * 3. Once the user clicks the link, the originating device claims tokens via POST /verify-email/state.
     */
    fun processEmailSignIn(request: EmailSignIn): SignupPendingResponse {
        val user = databaseService.findUserByEmailAndType(request.email, UserType.EMAIL)
            ?: throw KyokuException(
                errorCode = ErrorCode.NOT_FOUND,
                message = "No account found",
                fieldErrors = mapOf("email" to "No account found"),
            )

        if (!passwordEncoder.matches(
                request.password,
                user.passwordHash
            )
        ) throw KyokuException(
            errorCode = ErrorCode.UNAUTHORIZED,
            message = "Wrong password",
            fieldErrors = mapOf("password" to "Wrong password"),
        )

        val registrationId = UUID.randomUUID().toString()
        val verificationNonce = jwtService.generateOpaqueToken()
        val rawVerifyToken = jwtService.generateOpaqueToken()
        val verifyTokenHash = jwtService.sha256Hex(rawVerifyToken)

        val pending = PendingSignup(
            registrationId = registrationId,
            email = user.email,
            username = user.username,
            passwordHash = user.passwordHash,
            countryCode = user.countryCode,
            birthDate = user.birthDate,
            nonceHash = jwtService.sha256Hex(verificationNonce),
            verified = false,
            isLogin = true,
        )

        cacheService.savePendingSignup(
            pending = pending,
            verifyTokenHash = verifyTokenHash,
            ttlMinutes = properties.verifyEmail.ttlMinutes
        )

        val verificationUrl = "${properties.verifyEmail.baseUrl}?token=$rawVerifyToken"
        notificationService.publish(
            payload = NotificationPayload(
                type = NotificationType.VERIFY_EMAIL,
                email = user.email,
                username = user.username,
                verificationUrl = verificationUrl,
            )
        )

        return SignupPendingResponse(
            registrationId = registrationId,
            verificationNonce = verificationNonce,
            message = "Verification email sent. Please verify your email to complete login.",
        )
    }

    /**
     * Step 1 of email signup:
     * - Stores pending signup in Redis keyed by a server-generated registrationId.
     * - Generates a 256-bit verificationNonce, stores only its SHA-256 hash in Redis, and returns
     *   (registrationId, verificationNonce) to the originating device so the client stays dumb.
     * - Sends a separate single-use verification link token via RabbitMQ to the user's email.
     */
    fun processEmailSignUp(request: EmailSignUp): SignupPendingResponse {
        if (databaseService.existsByEmailAndType(
                request.email,
                UserType.EMAIL
            )
        ) throw KyokuException(
            errorCode = ErrorCode.CONFLICT,
            message = "Email already in use, try logging in.",
            fieldErrors = mapOf("email" to "Email already in use, try logging in."),
        )

        val registrationId = UUID.randomUUID().toString()
        val verificationNonce = jwtService.generateOpaqueToken()
        val rawVerifyToken = jwtService.generateOpaqueToken()
        val verifyTokenHash = jwtService.sha256Hex(rawVerifyToken)

        val pending = PendingSignup(
            registrationId = registrationId,
            email = request.email.lowercase(),
            username = request.username,
            passwordHash = passwordEncoder.encode(request.password),
            countryCode = request.countryCode,
            birthDate = request.birthDate,
            nonceHash = jwtService.sha256Hex(verificationNonce),
            verified = false,
        )

        cacheService.savePendingSignup(
            pending = pending,
            verifyTokenHash = verifyTokenHash,
            ttlMinutes = properties.verifyEmail.ttlMinutes
        )

        val verificationUrl = "${properties.verifyEmail.baseUrl}?token=$rawVerifyToken"
        notificationService.publish(
            payload = NotificationPayload(
                type = NotificationType.VERIFY_EMAIL,
                email = pending.email,
                username = pending.username,
                verificationUrl = verificationUrl,
            )
        )

        return SignupPendingResponse(
            registrationId = registrationId,
            verificationNonce = verificationNonce,
            message = "Verification email sent. Please verify your email to complete signup.",
        )
    }

    /**
     * Step 2 of email signup (user clicks link in inbox):
     * - Atomically consumes the email link token (GETDEL), creates the User row in MySQL,
     *   and marks the pending signup as verified so the originating device can claim its session.
     */
    fun verifyEmail(token: String): EmailVerificationStatus {
        val tokenHash = jwtService.sha256Hex(token)
        val registrationId = cacheService.consumeVerifyEmailToken(tokenHash)
            ?: return if (cacheService.isVerifyEmailTokenUsed(tokenHash)) EmailVerificationStatus.TOKEN_ALREADY_USED
            else EmailVerificationStatus.TOKEN_EXPIRED


        cacheService.markVerifyEmailTokenUsed(tokenHash, properties.verifyEmail.ttlMinutes)

        val pending = cacheService.getPendingSignup(registrationId)
            ?: return EmailVerificationStatus.TOKEN_EXPIRED

        if (pending.isLogin &&
            !databaseService.existsByEmailAndType(pending.email, UserType.EMAIL)
        ) return EmailVerificationStatus.USER_NOT_FOUND


        if (!pending.isLogin &&
            !databaseService.existsByEmailAndType(pending.email, UserType.EMAIL)
        ) databaseService.createUser(
            userType = UserType.EMAIL,
            email = pending.email,
            username = pending.username,
            passwordHash = pending.passwordHash,
            countryCode = pending.countryCode,
            birthDate = pending.birthDate,
        ).also {
            notificationService.publish(
                NotificationPayload(
                    type = NotificationType.WELCOME,
                    email = it.email,
                    username = it.username,
                )
            )
        }

        cacheService.updatePendingSignup(
            pending = pending.copy(verified = true),
            ttlMinutes = properties.verifyEmail.ttlMinutes
        )

        return EmailVerificationStatus.VALID
    }

    /**
     * Step 3 of email signup (originating device polls for completion):
     * - Verifies the device holds the server-issued verificationNonce (constant-time hash compare).
     * - Returns 409 CONFLICT while verification is still pending.
     * - Once verified, atomically redeems (GETDEL) the pending signup so tokens can only be issued once.
     */
    fun checkVerifyEmailState(request: VerifyEmailStateRequest): AuthResponse {
        val pending = cacheService.getPendingSignup(request.registrationId)
            ?: throw KyokuException(ErrorCode.NOT_FOUND, "Verification session not found or has expired.")

        val providedNonceHash = jwtService.sha256Hex(request.verificationNonce)
        if (!constantTimeEquals(providedNonceHash, pending.nonceHash)) {
            throw KyokuException(ErrorCode.UNAUTHORIZED, "Invalid verification state.")
        }

        if (!pending.verified) {
            throw KyokuException(ErrorCode.CONFLICT, "Email verification is still pending.", MessageType.INFO)
        }

        // Atomic single-use redemption via GETDEL
        val redeemed = cacheService.consumePendingSignup(request.registrationId)
            ?: throw KyokuException(ErrorCode.UNAUTHORIZED, "Verification session has already been claimed.")

        val user = databaseService.findUserByEmailAndType(redeemed.email, UserType.EMAIL)
            ?: throw KyokuException(ErrorCode.NOT_FOUND, "User not found.")

        return issueSession(user)
    }

    fun processGoogleAuth(request: GoogleAuth): AuthResponse {
        val idToken = try {
            googleIdTokenVerifier.verify(request.idToken)
        } catch (ex: Exception) {
            DebugUtils.w("Google ID token verification failed: ${ex.message}")
            null
        } ?: throw KyokuException(ErrorCode.UNAUTHORIZED, "Invalid Google ID token.")

        val payload = idToken.payload
        if (payload.emailVerified != true || payload.email.isNullOrBlank()) {
            throw KyokuException(ErrorCode.UNAUTHORIZED, "Google account email is not verified.")
        }

        val email = payload.email.lowercase()
        val googleSub = payload.subject
        val username = (payload["name"] as? String)?.takeIf { it.isNotBlank() } ?: email.substringBefore("@")
        val pictureUrl = payload["picture"] as? String

        val existing = databaseService.findUserByEmailAndType(email, UserType.GOOGLE)
        val user = if (existing != null) {
            // Verify Google sub binding
            if (!passwordEncoder.matches(googleSub, existing.passwordHash)) throw KyokuException(
                errorCode = ErrorCode.UNAUTHORIZED,
                message = "Google account mismatch."
            )

            notificationService.publish(
                NotificationPayload(
                    type = NotificationType.WELCOME_BACK,
                    email = existing.email,
                    username = existing.username,
                )
            )
            existing
        } else {
            databaseService.createUser(
                userType = UserType.GOOGLE,
                email = email,
                username = username,
                passwordHash = passwordEncoder.encode(googleSub),
                countryCode = request.countryCode,
                profileUrl = pictureUrl,
            ).also { created ->
                notificationService.publish(
                    NotificationPayload(
                        type = NotificationType.WELCOME,
                        email = created.email,
                        username = created.username,
                    )
                )
            }
        }

        return issueSession(user)
    }

    fun refreshToken(request: RefreshTokenRequest): ResponseToken {
        val tokenHash = jwtService.sha256Hex(request.refreshToken)
        val stored = databaseService.findRefreshTokenByHash(tokenHash)
            ?: throw KyokuException(ErrorCode.UNAUTHORIZED, "Invalid refresh token.")

        val now = Instant.now()
        if (stored.revokedAt != null) {
            // Reuse detection: revoke all active sessions for this user
            DebugUtils.w("Refresh token reuse detected for userId=${stored.userId}; revoking all active sessions.")
            databaseService.revokeAllRefreshTokens(stored.userId, now)
            throw KyokuException(ErrorCode.UNAUTHORIZED, "Refresh token reuse detected. Please log in again.")
        }

        if (stored.expiresAt.isBefore(now)) {
            databaseService.revokeRefreshToken(stored, now)
            throw KyokuException(ErrorCode.TOKEN_EXPIRED, "Refresh token has expired.")
        }

        // Rotate: revoke old token, issue new pair
        databaseService.revokeRefreshToken(stored, now)
        val newAccessToken = jwtService.generateAccessToken(stored.userId)
        val newRawRefresh = jwtService.generateOpaqueToken()
        databaseService.saveRefreshToken(
            userId = stored.userId,
            tokenHash = jwtService.sha256Hex(newRawRefresh),
            expiresAt = jwtService.refreshTokenExpiry(),
        )

        return ResponseToken(
            accessToken = newAccessToken,
            refreshToken = newRawRefresh,
        )
    }

    fun logout(userId: UserId, request: LogoutRequest) {
        val tokenHash = jwtService.sha256Hex(request.refreshToken)
        val stored = databaseService.findRefreshTokenByHash(tokenHash) ?: return
        if (stored.userId == userId && stored.revokedAt == null) {
            databaseService.revokeRefreshToken(stored)
        }
    }

    fun forgotPassword(request: ForgotPasswordRequest): MessageResponse {
        val user = databaseService.findUserByEmailAndType(request.email, UserType.EMAIL)
            ?: throw KyokuException(
                errorCode = ErrorCode.NOT_FOUND,
                message = "No account found",
                fieldErrors = mapOf("email" to "No account found"),
            )

        val otp = "%06d".format(secureRandom.nextInt(1_000_000))
        val otpHash = jwtService.sha256Hex(otp)
        // Store before publish so OTP is immediately valid when email arrives
        cacheService.saveForgotPasswordOtp(user.email, otpHash, properties.otp.ttlMinutes)
        notificationService.publish(
            NotificationPayload(
                type = NotificationType.FORGOT_PASSWORD_OTP,
                email = user.email,
                username = user.username,
                code = otp,
            )
        )

        return MessageResponse(
            message = "Verification code sent to your email.",
            type = MessageType.SUCCESS,
        )
    }

    fun verifyForgotPasswordOtp(request: VerifyOtpRequest): VerifyOtpResponse {
        val user = databaseService.findUserByEmailAndType(
            request.email,
            UserType.EMAIL
        ) ?: throw KyokuException(
            errorCode = ErrorCode.NOT_FOUND,
            message = "No account found",
            fieldErrors = mapOf("email" to "No account found"),
        )

        val storedHash = cacheService.getForgotPasswordOtpHash(request.email)
            ?: throw KyokuException(
                errorCode = ErrorCode.UNAUTHORIZED,
                message = "Code expired",
                fieldErrors = mapOf("otp" to "Code expired"),
            )

        val attempts = cacheService.incrementOtpAttempts(request.email)
        if (attempts > properties.otp.maxAttempts) {
            cacheService.clearForgotPasswordOtp(request.email)
            throw KyokuException(ErrorCode.RATE_LIMITED, "Too many requests. Please try again later.")
        }

        val providedHash = jwtService.sha256Hex(request.otp)
        if (!constantTimeEquals(providedHash, storedHash)) throw KyokuException(
            errorCode = ErrorCode.UNAUTHORIZED,
            message = "Incorrect code",
            fieldErrors = mapOf("otp" to "Incorrect code"),
        )

        cacheService.clearForgotPasswordOtp(request.email)

        val rawResetToken = jwtService.generateOpaqueToken()
        cacheService.savePasswordResetToken(
            tokenHash = jwtService.sha256Hex(rawResetToken),
            userId = user.id,
            ttlMinutes = properties.otp.ttlMinutes,
        )

        return VerifyOtpResponse(resetToken = rawResetToken)
    }

    fun resetPassword(request: ResetPasswordRequest): MessageResponse {
        val tokenHash = jwtService.sha256Hex(request.resetToken)
        val userId = cacheService.consumePasswordResetToken(tokenHash)
            ?: throw KyokuException(
                ErrorCode.UNAUTHORIZED,
                "Password reset session has expired. Please request a new code."
            )

        val user = databaseService.findUserById(userId)
            ?: throw KyokuException(ErrorCode.NOT_FOUND, "No account found")

        if (passwordEncoder.matches(request.newPassword, user.passwordHash)) {
            throw KyokuException(
                errorCode = ErrorCode.VALIDATION_FAILED,
                message = "Your new password must not be same as old password.",
                fieldErrors = mapOf("newPassword" to "Your new password must not be same as old password."),
            )
        }

        databaseService.updatePassword(userId, passwordEncoder.encode(request.newPassword))
        databaseService.revokeAllRefreshTokens(userId)
        cacheService.evictUser(userId)

        return MessageResponse("Password reset successfully.")
    }

    fun changePassword(userId: UserId, request: ChangePasswordRequest): MessageResponse {
        val user = databaseService.findUserById(userId)
            ?: throw KyokuException(ErrorCode.NOT_FOUND, "No account found")

        if (user.userType != UserType.EMAIL) throw KyokuException(
            ErrorCode.FORBIDDEN,
            "Password cannot be changed for ${user.userType.name} accounts."
        )

        if (!passwordEncoder.matches(
                request.currentPassword,
                user.passwordHash
            )
        ) throw KyokuException(
            errorCode = ErrorCode.UNAUTHORIZED,
            message = "Wrong password",
            fieldErrors = mapOf("currentPassword" to "Wrong password"),
        )

        if (passwordEncoder.matches(request.newPassword, user.passwordHash)) {
            throw KyokuException(
                errorCode = ErrorCode.VALIDATION_FAILED,
                message = "Your new password must not be same as old password.",
                fieldErrors = mapOf("newPassword" to "Your new password must not be same as old password."),
            )
        }

        databaseService.updatePassword(userId, passwordEncoder.encode(request.newPassword))
        databaseService.revokeAllRefreshTokens(userId)
        cacheService.evictUser(userId)

        return MessageResponse("Password updated successfully.")
    }

    private fun issueSession(user: DtoUser): AuthResponse {
        val accessToken = jwtService.generateAccessToken(user.id)
        val rawRefreshToken = jwtService.generateOpaqueToken()

        databaseService.saveRefreshToken(
            userId = user.id,
            tokenHash = jwtService.sha256Hex(rawRefreshToken),
            expiresAt = jwtService.refreshTokenExpiry(),
        )
        cacheService.cacheUser(user)

        return AuthResponse(
            accessToken = accessToken,
            refreshToken = rawRefreshToken,
            user = user.toResponseUser(),
        )
    }

    private fun constantTimeEquals(
        a: String,
        b: String,
    ): Boolean = MessageDigest.isEqual(
        a.toByteArray(Charsets.UTF_8),
        b.toByteArray(Charsets.UTF_8)
    )
}
