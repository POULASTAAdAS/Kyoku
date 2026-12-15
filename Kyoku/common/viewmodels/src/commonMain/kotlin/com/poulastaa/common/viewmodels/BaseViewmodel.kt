package com.poulastaa.common.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
                val message = when {
                    err == ApiError.Network.NO_INTERNET || err == ApiError.Network.SERIALISATION -> err.message
                    error.code <= 0 -> err.message
                    else -> error.message.ifBlank { err.message }
                }
                showSnackbar(message = message, type = SnackbarType.Error)

                true
            }

            else -> false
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
