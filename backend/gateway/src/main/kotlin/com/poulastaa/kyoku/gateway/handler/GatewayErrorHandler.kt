package com.poulastaa.kyoku.gateway.handler

import com.fasterxml.jackson.databind.ObjectMapper
import com.poulastaa.common.response.ApiError
import com.poulastaa.common.response.ErrorCode
import org.slf4j.LoggerFactory
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono

@Component
@Order(-2)
class GatewayErrorHandler(
    private val objectMapper: ObjectMapper,
) : ErrorWebExceptionHandler {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun handle(exchange: ServerWebExchange, ex: Throwable): Mono<Void> {
        val response = exchange.response
        if (response.isCommitted) return Mono.error(ex)

        val (status, errorCode, message) = when (ex) {
            is ResponseStatusException -> when (ex.statusCode) {
                HttpStatus.UNAUTHORIZED -> Triple(HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED, "Authentication is required.")
                HttpStatus.TOO_MANY_REQUESTS -> Triple(HttpStatus.TOO_MANY_REQUESTS, ErrorCode.RATE_LIMITED, "Too many requests. Please slow down.")
                HttpStatus.NOT_FOUND -> Triple(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Resource not found.")
                HttpStatus.SERVICE_UNAVAILABLE, HttpStatus.BAD_GATEWAY, HttpStatus.GATEWAY_TIMEOUT ->
                    Triple(HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.SERVICE_UNAVAILABLE, "Service is temporarily unavailable.")
                else -> Triple(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, "An unexpected error occurred.")
            }
            else -> {
                log.error("Unhandled gateway exception", ex)
                Triple(HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.SERVICE_UNAVAILABLE, "Service is temporarily unavailable.")
            }
        }

        response.statusCode = status
        response.headers.contentType = MediaType.APPLICATION_JSON
        val bytes = objectMapper.writeValueAsBytes(ApiError(code = errorCode.name, message = message))
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)))
    }
}
