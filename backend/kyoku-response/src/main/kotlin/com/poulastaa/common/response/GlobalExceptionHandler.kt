package com.poulastaa.common.response

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException

@RestControllerAdvice
class GlobalExceptionHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(KyokuException::class)
    fun handleKyokuException(ex: KyokuException): ResponseEntity<ApiError> =
        ResponseEntity.status(ex.errorCode.status).body(
            ApiError(
                code = ex.errorCode.name,
                message = ex.message,
                type = ex.type,
                errors = ex.fieldErrors?.takeIf { it.isNotEmpty() },
            )
        )

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ApiError> {
        val errors = ex.bindingResult.fieldErrors.associate { it.field to (it.defaultMessage ?: "invalid") }
        return ResponseEntity.badRequest().body(
            ApiError(
                code = ErrorCode.VALIDATION_FAILED.name,
                message = "One or more fields are invalid.",
                errors = errors,
            )
        )
    }

    @ExceptionHandler(
        HttpMessageNotReadableException::class,
        MissingServletRequestParameterException::class,
        MethodArgumentTypeMismatchException::class,
    )
    fun handleBadRequest(ex: Exception): ResponseEntity<ApiError> =
        ResponseEntity.badRequest().body(
            ApiError(
                code = ErrorCode.VALIDATION_FAILED.name,
                message = "Invalid request format or parameters.",
            )
        )

    @ExceptionHandler(NoResourceFoundException::class)
    fun handleNotFound(): ResponseEntity<ApiError> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(
            ApiError(
                code = ErrorCode.NOT_FOUND.name,
                message = "Resource not found.",
            )
        )

    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun handleMethodNotAllowed(): ResponseEntity<ApiError> =
        ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(
            ApiError(
                code = ErrorCode.VALIDATION_FAILED.name,
                message = "HTTP method not allowed.",
            )
        )

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception): ResponseEntity<ApiError> {
        log.error("Unhandled exception", ex)
        return ResponseEntity.internalServerError().body(
            ApiError(
                code = ErrorCode.INTERNAL_ERROR.name,
                message = "An unexpected error occurred.",
            )
        )
    }
}
