package com.poulastaa.common.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poulastaa.common.domain.model.DtoMessageResponse
import com.poulastaa.common.domain.result.ApiError
import com.poulastaa.common.domain.result.ErrorResponse
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.poulastaa.common.domain.result.Error as AppError

abstract class BaseViewmodel<UI_STATE, ACTION, EVENT>(initialSate: UI_STATE) : ViewModel() {
    protected val _uiState = MutableStateFlow(initialSate)
    val uiState = _uiState.asStateFlow().wrap()

    private val _event = Channel<EVENT>(Channel.BUFFERED)
    val event = _event.receiveAsFlow().wrap() // this wrap() allows us to use it in iOS

    fun onAction(action: ACTION) = viewModelScope.launch { handleAction(action) }

    protected fun onEvent(event: EVENT) {
        viewModelScope.launch { _event.send(event) }
    }

    protected fun handleCommonError(error: ErrorResponse<AppError>): Boolean =
        when (val err = error.error) {
            is ApiError.Network -> {
                val isClientSideError = err == ApiError.Network.NO_INTERNET ||
                        err == ApiError.Network.SERIALISATION ||
                        error.code <= 0
                val message = if (isClientSideError) err.message else error.message.ifBlank { err.message }
                val type = if (isClientSideError) SnackbarType.Error else error.type.toSnackbarType()
                showSnackbar(message = message, type = type)

                true
            }

            else -> false
        }

    protected fun showSnackbar(
        response: DtoMessageResponse,
        action: SnackbarAction? = null,
    ) {
        if (response.message.isNotBlank()) {
            showSnackbar(response.message, response.type.toSnackbarType(), action)
        }
    }

    protected fun showSnackbar(
        message: String,
        type: SnackbarType,
        action: SnackbarAction? = null,
    ) = CommonUiStateHolder.showSnackbar(message, type, action)

    protected inline fun updateState(block: UI_STATE.() -> UI_STATE) {
        _uiState.update { it.block() }
    }

    protected abstract suspend fun handleAction(action: ACTION)
}
