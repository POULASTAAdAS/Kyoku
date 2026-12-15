package com.poulastaa.common.response.logging

import jakarta.servlet.FilterChain
import jakarta.servlet.ReadListener
import jakarta.servlet.ServletInputStream
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletRequestWrapper
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.core.Ordered
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.servlet.HandlerMapping
import org.springframework.web.util.ContentCachingResponseWrapper
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStreamReader

class ServletRequestResponseLoggingFilter(
    private val properties: KyokuLoggingProperties,
) : OncePerRequestFilter(), Ordered {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun getOrder(): Int = Ordered.HIGHEST_PRECEDENCE

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val cachedRequest = CachedBodyHttpServletRequest(request)
        val wrappedResponse = response as? ContentCachingResponseWrapper
            ?: ContentCachingResponseWrapper(response)

        val fullUrl = buildFullUrl(cachedRequest)
        val reqHeaders = extractRequestHeaders(cachedRequest)
        val reqBody = HttpLogFormatter.decodeBody(
            cachedRequest.cachedBody,
            cachedRequest.contentType,
            properties.maxBodyBytes,
        )

        log.info(
            HttpLogFormatter.formatRequest(
                method = cachedRequest.method,
                url = fullUrl,
                requestHeaders = reqHeaders,
                requestBody = reqBody,
                redactSecrets = properties.redactSecrets,
            )
        )

        val startNs = System.nanoTime()
        try {
            filterChain.doFilter(cachedRequest, wrappedResponse)
        } finally {
            val durationMs = (System.nanoTime() - startNs) / 1_000_000
            val resBody = HttpLogFormatter.decodeBody(
                wrappedResponse.contentAsByteArray,
                wrappedResponse.contentType,
                properties.maxBodyBytes,
            )
            val handlerLocation = HandlerLocationResolver.resolve(
                cachedRequest.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE),
            )
            if (handlerLocation != null && !wrappedResponse.isCommitted) {
                wrappedResponse.setHeader(HttpLogFormatter.HANDLER_HEADER, handlerLocation)
            }

            log.info(
                HttpLogFormatter.formatResponse(
                    method = cachedRequest.method,
                    url = fullUrl,
                    status = wrappedResponse.status,
                    responseBody = resBody,
                    durationMs = durationMs,
                    redactSecrets = properties.redactSecrets,
                    handlerLocation = handlerLocation,
                )
            )
            wrappedResponse.copyBodyToResponse()
        }
    }

    private fun buildFullUrl(request: HttpServletRequest): String {
        val url = request.requestURL.toString()
        val query = request.queryString
        return if (query.isNullOrBlank()) url else "$url?$query"
    }

    private fun extractRequestHeaders(request: HttpServletRequest): Map<String, List<String>> {
        val map = LinkedHashMap<String, List<String>>()
        val names = request.headerNames ?: return map
        while (names.hasMoreElements()) {
            val name = names.nextElement()
            val values = mutableListOf<String>()
            val headerValues = request.getHeaders(name)
            while (headerValues.hasMoreElements()) {
                values.add(headerValues.nextElement())
            }
            map[name] = values
        }
        return map
    }

    private class CachedBodyHttpServletRequest(
        request: HttpServletRequest,
    ) : HttpServletRequestWrapper(request) {

        val cachedBody: ByteArray = request.inputStream.readAllBytes()

        override fun getInputStream(): ServletInputStream {
            val bais = ByteArrayInputStream(cachedBody)
            return object : ServletInputStream() {
                override fun read(): Int = bais.read()
                override fun read(b: ByteArray, off: Int, len: Int): Int = bais.read(b, off, len)
                override fun isFinished(): Boolean = bais.available() == 0
                override fun isReady(): Boolean = true
                override fun setReadListener(readListener: ReadListener?) = Unit
            }
        }

        override fun getReader(): BufferedReader =
            BufferedReader(InputStreamReader(inputStream, characterEncoding ?: Charsets.UTF_8.name()))
    }
}
