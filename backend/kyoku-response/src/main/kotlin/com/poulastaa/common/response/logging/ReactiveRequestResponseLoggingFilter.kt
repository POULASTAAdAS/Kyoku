package com.poulastaa.common.response.logging

import org.reactivestreams.Publisher
import org.slf4j.LoggerFactory
import org.springframework.core.Ordered
import org.springframework.core.io.buffer.DataBuffer
import org.springframework.core.io.buffer.DataBufferFactory
import org.springframework.core.io.buffer.DataBufferUtils
import org.springframework.http.server.reactive.ServerHttpRequestDecorator
import org.springframework.http.server.reactive.ServerHttpResponseDecorator
import org.springframework.web.reactive.HandlerMapping
import org.springframework.web.server.ServerWebExchange
import org.springframework.web.server.WebFilter
import org.springframework.web.server.WebFilterChain
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicReference

class ReactiveRequestResponseLoggingFilter(
    private val properties: KyokuLoggingProperties,
) : WebFilter, Ordered {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun getOrder(): Int = Ordered.HIGHEST_PRECEDENCE

    override fun filter(exchange: ServerWebExchange, chain: WebFilterChain): Mono<Void> {
        val request = exchange.request
        val method = request.method.name()
        val fullUrl = request.uri.toString()
        val reqHeaders = request.headers.entries.associate { it.key to it.value.toList() }
        val reqContentType = request.headers.contentType?.toString()
        val bufferFactory: DataBufferFactory = exchange.response.bufferFactory()

        val responseBodyStream = ByteArrayOutputStream()
        val downstreamHandler = AtomicReference<String?>(null)

        exchange.response.beforeCommit {
            val headerVal = exchange.response.headers.getFirst(HttpLogFormatter.HANDLER_HEADER)
            if (headerVal != null) {
                downstreamHandler.compareAndSet(null, headerVal)
                exchange.response.headers.remove(HttpLogFormatter.HANDLER_HEADER)
            }
            Mono.empty()
        }

        val decoratedResponse = object : ServerHttpResponseDecorator(exchange.response) {
            override fun writeWith(body: Publisher<out DataBuffer>): Mono<Void> {
                val loggedBody = Flux.from(body).map { dataBuffer ->
                    val bytes = ByteArray(dataBuffer.readableByteCount())
                    dataBuffer.read(bytes)
                    DataBufferUtils.release(dataBuffer)
                    val remaining = properties.maxBodyBytes - responseBodyStream.size()
                    if (remaining > 0) {
                        responseBodyStream.write(bytes, 0, minOf(bytes.size, remaining))
                    }
                    bufferFactory.wrap(bytes)
                }
                return super.writeWith(loggedBody)
            }
        }

        return DataBufferUtils.join(request.body)
            .map { dataBuffer ->
                val bytes = ByteArray(dataBuffer.readableByteCount())
                dataBuffer.read(bytes)
                DataBufferUtils.release(dataBuffer)
                bytes
            }
            .defaultIfEmpty(ByteArray(0))
            .flatMap { requestBytes ->
                val reqBody = HttpLogFormatter.decodeBody(requestBytes, reqContentType, properties.maxBodyBytes)
                log.info(
                    HttpLogFormatter.formatRequest(
                        method = method,
                        url = fullUrl,
                        requestHeaders = reqHeaders,
                        requestBody = reqBody,
                        redactSecrets = properties.redactSecrets,
                    )
                )

                val decoratedRequest = object : ServerHttpRequestDecorator(request) {
                    override fun getBody(): Flux<DataBuffer> =
                        if (requestBytes.isEmpty()) Flux.empty()
                        else Flux.defer { Mono.just(bufferFactory.wrap(requestBytes)) }
                }

                val mutatedExchange = exchange.mutate()
                    .request(decoratedRequest)
                    .response(decoratedResponse)
                    .build()

                val startNs = System.nanoTime()
                chain.filter(mutatedExchange).doFinally {
                    val durationMs = (System.nanoTime() - startNs) / 1_000_000
                    val status = mutatedExchange.response.statusCode?.value() ?: 0
                    val resContentType = mutatedExchange.response.headers.contentType?.toString()
                    val resBody = HttpLogFormatter.decodeBody(
                        responseBodyStream.toByteArray(),
                        resContentType,
                        properties.maxBodyBytes,
                    )
                    val handlerLocation = downstreamHandler.get()
                        ?: HandlerLocationResolver.resolve(
                            mutatedExchange.getAttribute<Any>(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE),
                        )

                    log.info(
                        HttpLogFormatter.formatResponse(
                            method = method,
                            url = fullUrl,
                            status = status,
                            responseBody = resBody,
                            durationMs = durationMs,
                            redactSecrets = properties.redactSecrets,
                            handlerLocation = handlerLocation,
                        )
                    )
                }
            }
    }
}
