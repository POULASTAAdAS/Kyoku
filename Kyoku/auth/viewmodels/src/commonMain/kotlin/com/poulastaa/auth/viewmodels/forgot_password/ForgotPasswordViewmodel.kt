package com.poulastaa.auth.viewmodels.forgot_password

import com.poulastaa.auth.domain.AuthRepository
import com.poulastaa.auth.viewmodels.utils.emailError
import com.poulastaa.auth.viewmodels.utils.normalizedEmail
import com.poulastaa.common.domain.result.ApiError
import com.poulastaa.common.domain.result.AppResult
import com.poulastaa.common.viewmodels.BaseViewmodel
import com.poulastaa.common.viewmodels.SnackbarType
import com.poulastaa.common.viewmodels.states.UiTextFiledState

class ForgotPasswordViewmodel(
    private val repo: AuthRepository,
) : BaseViewmodel<ForgotPasswordUiState, ForgotPasswordUiAction, ForgotPasswordUiEvent>(
    initialSate = ForgotPasswordUiState(),
) {
    override suspend fun handleAction(action: ForgotPasswordUiAction) {
        if (_uiState.value.isMakingApiCall) return

        when (action) {
            // Validated on GetOtp only, like sign-in; typing clears any previous error.
            is ForgotPasswordUiAction.OnEmailChange -> updateState {
                copy(email = UiTextFiledState(value = action.email.normalizedEmail()))
            }

            is ForgotPasswordUiAction.GetOtp -> {
                val email = _uiState.value.email.value.normalizedEmail()
                val emailError = email.emailError()

                if (emailError != null) {
                    updateState {
                        copy(
                            email = UiTextFiledState(
                                value = email,
                                isError = true,
                                errorMessage = emailError,
                            ),
                        )
                    }

                    return
                }

                updateState {
                    copy(
                        isMakingApiCall = true,
                        email = UiTextFiledState(
                            value = email,
                            isError = false,
                            errorMessage = emailError ?: "",
                        ),
                    )
                }

                when (val result = repo.sendForgotPasswordMail(email)) {
                    is AppResult.Error -> {
                        updateState { copy(isMakingApiCall = false) }
                        if (handleCommonError(result.error).not()) {
                            showSnackbar(
                                result.error.message.ifBlank { ApiError.Network.SOMETHING_WENT_WRONG.message },
                                SnackbarType.Error,
                            )
                        }
                    }

                    is AppResult.Success -> {
                        updateState { copy(isMakingApiCall = false) }
                        if (result.response.isNotBlank()) {
                            showSnackbar(result.response, SnackbarType.Success)
                        }
                        onEvent(ForgotPasswordUiEvent.NavigateToOtp(email))
                    }
                }
            }
        }
    }
}
