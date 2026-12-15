package com.poulastaa.auth.data

import com.poulastaa.auth.domain.AuthLocalDatasource
import com.poulastaa.auth.domain.AuthRemoteDatasource
import com.poulastaa.auth.domain.AuthRepository
import com.poulastaa.auth.domain.model.DtoAuthResponse
import com.poulastaa.auth.domain.model.DtoPendingVerification
import com.poulastaa.common.domain.model.DtoSavedScreen
import com.poulastaa.common.domain.model.DtoMessageResponse
import com.poulastaa.common.domain.model.DtoUser
import com.poulastaa.common.domain.result.ApiError
import com.poulastaa.common.domain.result.AppResult
import com.poulastaa.common.domain.result.map
import org.koin.core.annotation.Single

// TODO: read the setup screen from the auth response once the server returns it; every user is treated as new for now.
private val DEFAULT_SETUP_SCREEN = DtoSavedScreen.IMPORT_PLAYLIST

@Single(binds = [AuthRepository::class])
class RemoteAuthRepository(
    private val remote: AuthRemoteDatasource,
    private val local: AuthLocalDatasource,
) : AuthRepository {
    override suspend fun signIn(
        email: String,
        password: String,
    ): AppResult<DtoPendingVerification, ApiError> =
        remote.signIn(email, password)

    override suspend fun signUp(
        email: String,
        username: String,
        password: String,
    ): AppResult<DtoPendingVerification, ApiError> =
        remote.signUp(email, username, password)

    override suspend fun checkVerificationStatus(
        registrationId: String,
        verificationNonce: String,
    ): AppResult<DtoUser, ApiError> {
        val result = remote.checkVerificationStatus(registrationId, verificationNonce)
        result.saveAuthData()
        return result.map { it.user }
    }


    override suspend fun googleAuth(token: String): AppResult<DtoUser, ApiError> {
        val response = remote.googleAuth(token)
        response.saveAuthData()

        return response.map { it.user }
    }

    override suspend fun sendForgotPasswordMail(email: String): AppResult<DtoMessageResponse, ApiError> =
        remote.sendForgotPasswordMail(email)

    override suspend fun validateForgotPasswordOtp(
        email: String,
        otp: String,
    ): AppResult<String, ApiError> = remote.validateForgotPasswordOtp(email, otp)

    override suspend fun resetPassword(
        password: String,
        token: String,
    ): AppResult<DtoMessageResponse, ApiError> = remote.resetPassword(password, token)

    // TODO: check what is the best way to save onboarding/setup screen state from auth responses
    // (both email verification completion and Google login) — e.g. if a user is half-way through
    // onboarding, the backend should return the setup screen in AuthResponse since just returning
    // `isNewUser` is not enough.
    private suspend fun AppResult<DtoAuthResponse, ApiError>.saveAuthData() {
        if (this is AppResult.Success) {
            local.saveUser(response.user)
            local.saveTokens(response.tokens)
            local.saveSetupScreen(DEFAULT_SETUP_SCREEN)
        }
    }
}
