package com.poulastaa.common.response.logging

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.core.Ordered
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.util.ContentCachingRequestWrapper
import org.springframework.web.util.ContentCachingResponseWrapper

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
        val wrappedRequest = request as? ContentCachingRequestWrapper
            ?: ContentCachingRequestWrapper(request, properties.maxBodyBytes)
        val wrappedResponse = response as? ContentCachingResponseWrapper
            ?: ContentCachingResponseWrapper(response)

        val startNs = System.nanoTime()
        try {
            filterChain.doFilter(wrappedRequest, wrappedResponse)
        } finally {
            val durationMs = (System.nanoTime() - startNs) / 1_000_000
            val fullUrl = buildFullUrl(wrappedRequest)
            val reqHeaders = extractRequestHeaders(wrappedRequest)
            val resHeaders = extractResponseHeaders(wrappedResponse)
            val reqBody = HttpLogFormatter.decodeBody(
                wrappedRequest.contentAsByteArray,
                wrappedRequest.contentType,
                properties.maxBodyBytes,
            )
            val resBody = HttpLogFormatter.decodeBody(
                wrappedResponse.contentAsByteArray,
                wrappedResponse.contentType,
                properties.maxBodyBytes,
            )

            log.info(
                HttpLogFormatter.formatExchange(
                    method = wrappedRequest.method,
                    url = fullUrl,
                    requestHeaders = reqHeaders,
                    requestBody = reqBody,
                    status = wrappedResponse.status,
                    responseHeaders = resHeaders,
                    responseBody = resBody,
                    durationMs = durationMs,
                    redactSecrets = properties.redactSecrets,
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

    private fun extractResponseHeaders(response: HttpServletResponse): Map<String, List<String>> {
        val map = LinkedHashMap<String, List<String>>()
        for (name in response.headerNames) {
            map[name] = response.getHeaders(name).toList()
        }
        return map
    }
}
