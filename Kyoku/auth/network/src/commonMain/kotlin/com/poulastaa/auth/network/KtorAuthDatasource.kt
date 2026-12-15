package com.poulastaa.auth.network

import com.poulastaa.auth.domain.AuthRemoteDatasource
import com.poulastaa.auth.domain.model.DtoAuthResponse
import com.poulastaa.auth.domain.model.DtoPendingVerification
import com.poulastaa.auth.network.model.AuthResponse
import com.poulastaa.auth.network.model.ForgotPasswordRequest
import com.poulastaa.auth.network.model.GoogleAuthRequest
import com.poulastaa.auth.network.model.OtpValidationResponse
import com.poulastaa.auth.network.model.ResetPasswordRequest
import com.poulastaa.auth.network.model.SignInRequest
import com.poulastaa.auth.network.model.SignUpRequest
import com.poulastaa.auth.network.model.SignupPendingResponse
import com.poulastaa.auth.network.model.VerifyEmailStateRequest
import com.poulastaa.auth.network.model.VerifyOtpRequest
import com.poulastaa.common.domain.model.DtoMessageResponse
import com.poulastaa.common.domain.result.ApiError
import com.poulastaa.common.domain.result.AppResult
import com.poulastaa.common.domain.result.map
import com.poulastaa.common.network.ApiEndpoints
import com.poulastaa.common.network.ApiRequestType
import com.poulastaa.common.network.model.ApiMessageResponse
import com.poulastaa.common.network.req
import com.poulastaa.platfrom.PlatformUtils
import io.ktor.client.HttpClient
import org.koin.core.annotation.Single

@Single(binds = [AuthRemoteDatasource::class])
class KtorAuthDatasource(
    private val client: HttpClient,
) : AuthRemoteDatasource {
    override suspend fun signIn(
        email: String,
        password: String,
    ): AppResult<DtoPendingVerification, ApiError> =
        client.req<SignInRequest, SignupPendingResponse, ApiError.Network>(
            route = ApiEndpoints.Auth.SIGN_IN,
            type = ApiRequestType.POST,
            body = SignInRequest(email, password),
        ).map(SignupPendingResponse::toDto)

    override suspend fun checkVerificationStatus(
        registrationId: String,
        verificationNonce: String,
    ): AppResult<DtoAuthResponse, ApiError> =
        client.req<VerifyEmailStateRequest, AuthResponse, ApiError.Network>(
            route = ApiEndpoints.Auth.CHECK_VERIFICATION_MAIL_STATE,
            type = ApiRequestType.POST,
            body = VerifyEmailStateRequest(
                registrationId = registrationId,
                verificationNonce = verificationNonce,
            ),
        ).map(AuthResponse::toDto)

    override suspend fun signUp(
        email: String,
        username: String,
        password: String,
    ): AppResult<DtoPendingVerification, ApiError> =
        client.req<SignUpRequest, SignupPendingResponse, ApiError.Network>(
            route = ApiEndpoints.Auth.SIGN_UP,
            type = ApiRequestType.POST,
            body = SignUpRequest(
                email = email,
                username = username,
                password = password,
                countryCode = PlatformUtils.countryCode,
            ),
        ).map(SignupPendingResponse::toDto)

    override suspend fun googleAuth(token: String): AppResult<DtoAuthResponse, ApiError> =
        client.req<GoogleAuthRequest, AuthResponse, ApiError.Network>(
            route = ApiEndpoints.Auth.GOOGLE_AUTH,
            type = ApiRequestType.POST,
            body = GoogleAuthRequest(
                idToken = token,
                countryCode = PlatformUtils.countryCode,
            ),
        ).map(AuthResponse::toDto)

    override suspend fun sendForgotPasswordMail(email: String): AppResult<DtoMessageResponse, ApiError> =
        client.req<ForgotPasswordRequest, ApiMessageResponse, ApiError.Network>(
            route = ApiEndpoints.Auth.FORGOT_PASSWORD,
            type = ApiRequestType.POST,
            body = ForgotPasswordRequest(email = email),
        ).map(ApiMessageResponse::toDto)

    override suspend fun validateForgotPasswordOtp(
        email: String,
        otp: String,
    ): AppResult<String, ApiError> =
        client.req<VerifyOtpRequest, OtpValidationResponse, ApiError.Network>(
            route = ApiEndpoints.Auth.VALIDATE_PASSWORD_OTP,
            type = ApiRequestType.POST,
            body = VerifyOtpRequest(
                email = email,
                otp = otp,
            ),
        ).map(OtpValidationResponse::resetToken)

    override suspend fun resetPassword(
        password: String,
        token: String,
    ): AppResult<DtoMessageResponse, ApiError> =
        client.req<ResetPasswordRequest, ApiMessageResponse, ApiError.Network>(
            route = ApiEndpoints.Auth.RESET_PASSWORD,
            type = ApiRequestType.POST,
            body = ResetPasswordRequest(
                resetToken = token,
                newPassword = password,
            ),
        ).map(ApiMessageResponse::toDto)
}
