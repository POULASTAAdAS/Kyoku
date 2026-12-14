package com.poulastaa.common.response.logging

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "kyoku.logging")
data class KyokuLoggingProperties(
    val redactSecrets: Boolean = false,
    val maxBodyBytes: Int = 65_536,
)

internal object HttpLogFormatter {

    private val HOP_BY_HOP_HEADERS = setOf(
        "content-length",
        "host",
        "connection",
        "accept-encoding",
        "transfer-encoding",
    )

    private val SENSITIVE_HEADERS = setOf(
        "authorization",
        "cookie",
        "set-cookie",
        "x-api-key",
    )

    fun formatExchange(
        method: String,
        url: String,
        requestHeaders: Map<String, List<String>>,
        requestBody: String?,
        status: Int,
        responseHeaders: Map<String, List<String>>,
        responseBody: String?,
        durationMs: Long,
        redactSecrets: Boolean,
    ): String {
        val displayUrl = if (redactSecrets) redactUrl(url) else url
        val sanitizedReqHeaders = sanitizeHeaders(requestHeaders, redactSecrets)
        val sanitizedResHeaders = sanitizeHeaders(responseHeaders, redactSecrets)
        val curl = toCurl(method, displayUrl, sanitizedReqHeaders, requestBody)

        return buildString {
            appendLine()
            appendLine("--> $method $displayUrl")
            appendLine("CURL: $curl")
            if (sanitizedReqHeaders.isNotEmpty()) {
                appendLine("REQ HEADERS:")
                sanitizedReqHeaders.forEach { (k, vals) ->
                    vals.forEach { v -> appendLine("  $k: $v") }
                }
            }
            if (!requestBody.isNullOrBlank()) {
                appendLine("REQ BODY: $requestBody")
            }
            appendLine("<-- $status $method $displayUrl (${durationMs}ms)")
            if (sanitizedResHeaders.isNotEmpty()) {
                appendLine("RES HEADERS:")
                sanitizedResHeaders.forEach { (k, vals) ->
                    vals.forEach { v -> appendLine("  $k: $v") }
                }
            }
            if (!responseBody.isNullOrBlank()) {
                appendLine("RES BODY: $responseBody")
            }
        }.trimEnd()
    }

    fun toCurl(
        method: String,
        url: String,
        headers: Map<String, List<String>>,
        body: String?,
    ): String = buildString {
        append("curl -X $method '${url.escapeCurl()}'")
        headers.forEach { (key, values) ->
            if (key.lowercase() in HOP_BY_HOP_HEADERS) return@forEach
            values.filter { it.isNotBlank() }.forEach { value ->
                append(" -H '$key: ${value.escapeCurl()}'")
            }
        }
        if (!body.isNullOrBlank()) {
            val compact = body.replace("\r\n", "").replace("\n", "")
            append(" --data-raw '${compact.escapeCurl()}'")
        }
    }

    fun decodeBody(bytes: ByteArray, contentType: String?, maxBytes: Int): String? {
        if (bytes.isEmpty()) return null
        if (!isTextualContentType(contentType)) return "<binary ${bytes.size} bytes>"
        val truncated = bytes.size > maxBytes
        val slice = if (truncated) bytes.copyOf(maxBytes) else bytes
        val text = String(slice, Charsets.UTF_8)
        return if (truncated) "$text... (truncated, ${bytes.size} bytes total)" else text
    }

    private fun isTextualContentType(contentType: String?): Boolean {
        if (contentType.isNullOrBlank()) return true
        val lower = contentType.lowercase()
        return lower.contains("json") ||
                lower.contains("text") ||
                lower.contains("xml") ||
                lower.contains("form-urlencoded") ||
                lower.contains("javascript")
    }

    private fun sanitizeHeaders(
        headers: Map<String, List<String>>,
        redactSecrets: Boolean,
    ): Map<String, List<String>> {
        if (!redactSecrets) return headers
        return headers.mapValues { (key, values) ->
            if (key.lowercase() in SENSITIVE_HEADERS) listOf("***") else values
        }
    }

    private fun redactUrl(url: String): String {
        val qIdx = url.indexOf('?')
        if (qIdx == -1) return url
        val base = url.substring(0, qIdx)
        val query = url.substring(qIdx + 1)
        val redacted = query.split("&").joinToString("&") { param ->
            val eq = param.indexOf('=')
            if (eq == -1) param
            else {
                val key = param.substring(0, eq)
                if (key.contains("token", ignoreCase = true) || key.contains("password", ignoreCase = true)) "$key=***"
                else param
            }
        }
        return "$base?$redacted"
    }

    private fun String.escapeCurl(): String = replace("'", "'\\''")
}
