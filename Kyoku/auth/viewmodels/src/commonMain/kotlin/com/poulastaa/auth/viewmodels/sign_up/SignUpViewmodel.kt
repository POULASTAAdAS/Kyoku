package com.poulastaa.auth.viewmodels.sign_up

import com.poulastaa.auth.domain.AuthRepository
import com.poulastaa.auth.domain.PasswordCredentialStore
import com.poulastaa.auth.domain.model.DtoPendingVerification
import com.poulastaa.auth.viewmodels.utils.MAX_AUTH_POLLING_COUNT
import com.poulastaa.auth.viewmodels.utils.emailError
import com.poulastaa.auth.viewmodels.utils.normalizedEmail
import com.poulastaa.auth.viewmodels.utils.normalizedPassword
import com.poulastaa.auth.viewmodels.utils.normalizedUsername
import com.poulastaa.auth.viewmodels.utils.offerToSave
import com.poulastaa.auth.viewmodels.utils.passwordError
import com.poulastaa.auth.viewmodels.utils.usernameError
import com.poulastaa.auth.viewmodels.utils.usernameInputError
import com.poulastaa.common.domain.result.ApiError
import com.poulastaa.common.domain.result.AppResult
import com.poulastaa.common.domain.result.ErrorResponse
import com.poulastaa.common.viewmodels.BaseViewmodel
import com.poulastaa.common.viewmodels.SnackbarType
import com.poulastaa.common.viewmodels.states.UiTextFiledState
import com.poulastaa.common.viewmodels.stringVerificationMailSent
import com.poulastaa.common.viewmodels.toSnackbarType
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import com.poulastaa.common.domain.result.Error as NetworkError

private const val TAG = "SignUpViewmodel"

class SignUpViewmodel(
    private val repo: AuthRepository,
    private val credentialStore: PasswordCredentialStore,
) : BaseViewmodel<SingUpUiState, SignUpUiAction, SignUpUiEvent>(
    initialSate = SingUpUiState(),
) {
    private var currentAuthPollingCount = 0

    override suspend fun handleAction(action: SignUpUiAction) {
        val isGoogleAuthCompletion = action is SignUpUiAction.OnGoogleTokenReceived ||
                action == SignUpUiAction.OnGoogleAuthCanceled

        if ((_uiState.value.isMakingApiCall || _uiState.value.isGoogleAuthInProgress) &&
            action != SignUpUiAction.OnPasswordVisibilityToggle &&
            isGoogleAuthCompletion.not()
        ) return

        when (action) {
            is SignUpUiAction.OnEmailChange -> updateState {
                copy(email = UiTextFiledState(value = action.email.normalizedEmail()))
            }

            is SignUpUiAction.OnPasswordChange -> updateState {
                copy(password = UiTextFiledState(value = action.password.normalizedPassword()))
            }

            is SignUpUiAction.OnUsernameChange -> {
                val username = action.username.normalizedUsername()
                val usernameError = username.usernameInputError()

                updateState {
                    copy(
                        username = UiTextFiledState(
                            value = username,
                            isError = usernameError != null,
                            errorMessage = usernameError,
                        )
                    )
                }
            }

            SignUpUiAction.OnGoogleSignInClick -> updateState { copy(isGoogleAuthInProgress = true) }

            is SignUpUiAction.OnGoogleTokenReceived -> {
                when (val result = repo.googleAuth(action.token)) {
                    is AppResult.Error -> {
                        updateState { copy(isGoogleAuthInProgress = false) }
                        handleSignUpError(result.error)
                    }

                    is AppResult.Success -> {
                        updateState { copy(isGoogleAuthInProgress = false) }

                        if (result.response.isNewUser) onEvent(SignUpUiEvent.NavigateToImportPlaylist)
                        else onEvent(SignUpUiEvent.NavigateToHome)
                    }
                }
            }

            SignUpUiAction.OnGoogleAuthCanceled -> updateState { copy(isGoogleAuthInProgress = false) }

            is SignUpUiAction.SignUp -> {
                val email = _uiState.value.email.value.normalizedEmail()
                val username = _uiState.value.username.value.normalizedUsername()
                val password = _uiState.value.password.value.normalizedPassword()

                val emailError = email.emailError()
                val usernameError = username.usernameError()
                val passwordError = password.passwordError()

                updateState {
                    copy(
                        isMakingApiCall = emailError == null && usernameError == null && passwordError == null,
                        email = UiTextFiledState(
                            value = email,
                            isError = emailError != null,
                            errorMessage = emailError,
                        ),
                        username = UiTextFiledState(
                            value = username,
                            isError = usernameError != null,
                            errorMessage = usernameError,
                        ),
                        password = UiTextFiledState(
                            value = password,
                            isError = passwordError != null,
                            errorMessage = passwordError,
                        ),
                    )
                }

                if (emailError != null || passwordError != null || usernameError != null) return

                when (val result = repo.signUp(email, username, password)) {
                    is AppResult.Error -> {
                        updateState { copy(isMakingApiCall = false) }
                        handleSignUpError(result.error)
                    }

                    is AppResult.Success -> {
                        showSnackbar(
                            message = result.response.message.ifBlank { stringVerificationMailSent() },
                            type = SnackbarType.Success,
                        )

                        pollVerificationStatus(
                            email = email,
                            password = password,
                            pending = result.response,
                        )
                    }
                }
            }

            SignUpUiAction.OnLoginClick -> onEvent(SignUpUiEvent.NavigateToLogIn)

            SignUpUiAction.OnPasswordVisibilityToggle -> updateState {
                copy(isPasswordVisible = isPasswordVisible.not())
            }
        }
    }

    private suspend fun pollVerificationStatus(
        email: String,
        password: String,
        pending: DtoPendingVerification,
    ) {
        currentAuthPollingCount = 0
        while (true) {
            if (currentAuthPollingCount >= MAX_AUTH_POLLING_COUNT) {
                updateState { copy(isMakingApiCall = false) }
                currentAuthPollingCount = 0
                return
            }

            delay(VERIFICATION_POLL_INTERVAL_MS.milliseconds)
            currentAuthPollingCount += 1

            when (
                val result = repo.checkVerificationStatus(
                    registrationId = pending.registrationId,
                    verificationNonce = pending.verificationNonce,
                )
            ) {
                is AppResult.Error -> {
                    if (result.error.code == HTTP_CONFLICT) continue

                    updateState { copy(isMakingApiCall = false) }
                    handleSignUpError(result.error)
                    return
                }

                is AppResult.Success -> {
                    updateState { copy(isMakingApiCall = false) }
                    // New account, so there is nothing saved yet to compare against.
                    credentialStore.offerToSave(email, password, ::showSnackbar)

                    onEvent(SignUpUiEvent.NavigateToImportPlaylist)
                    return
                }
            }
        }
    }

    private fun handleSignUpError(error: ErrorResponse<NetworkError>) {
        val emailError = error.fieldErrors["email"]
        val usernameError = error.fieldErrors["username"]
        val passwordError = error.fieldErrors["password"]

        if (emailError != null || usernameError != null || passwordError != null) {
            updateState {
                copy(
                    email = if (emailError != null) email.copy(isError = true, errorMessage = emailError) else email,
                    username = if (usernameError != null) username.copy(isError = true, errorMessage = usernameError) else username,
                    password = if (passwordError != null) password.copy(isError = true, errorMessage = passwordError) else password,
                )
            }
            return
        }

        if (handleCommonError(error)) return

        showSnackbar(
            error.message.ifBlank { ApiError.Network.SOMETHING_WENT_WRONG.message },
            error.type.toSnackbarType(),
        )
    }

    private companion object {
        const val VERIFICATION_POLL_INTERVAL_MS = 5_000L
        const val HTTP_CONFLICT = 409
    }
}
