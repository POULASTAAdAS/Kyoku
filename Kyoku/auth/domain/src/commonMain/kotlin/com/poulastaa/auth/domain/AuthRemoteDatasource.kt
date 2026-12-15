package com.poulastaa.auth.domain

import com.poulastaa.auth.domain.model.DtoAuthResponse
import com.poulastaa.auth.domain.model.DtoPendingVerification
import com.poulastaa.common.domain.model.DtoMessageResponse
import com.poulastaa.common.domain.result.ApiError
import com.poulastaa.common.domain.result.AppResult

interface AuthRemoteDatasource {
    suspend fun signIn(email: String, password: String): AppResult<DtoPendingVerification, ApiError>
    suspend fun signUp(email: String, username: String, password: String): AppResult<DtoPendingVerification, ApiError>
    suspend fun checkVerificationStatus(
        registrationId: String,
        verificationNonce: String,
    ): AppResult<DtoAuthResponse, ApiError>
    suspend fun googleAuth(token: String): AppResult<DtoAuthResponse, ApiError>
    suspend fun sendForgotPasswordMail(email: String): AppResult<DtoMessageResponse, ApiError>
    suspend fun validateForgotPasswordOtp(email: String, otp: String): AppResult<String, ApiError>
    suspend fun resetPassword(password: String, token: String): AppResult<DtoMessageResponse, ApiError>
}
