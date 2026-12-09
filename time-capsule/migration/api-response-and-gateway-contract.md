# Kyoku API Response Contract & Thin-Gateway Forwarding

> **Decision:** Expose standard HTTP/REST controllers directly on domain services (`identity`, `catalog`, `library`, `file`), keep `gateway` as a thin reverse proxy, and standardize responses using **raw DTOs on `2xx`** + a **single `ApiError` JSON pattern on `4xx`/`5xx`** via a shared `kyoku-web-common` Gradle module.

---

## 1. Request Flow (Thin Gateway, Smart Services)

The gateway **never** parses request JSON, runs business validation, or wraps/rewrites response bodies. It only handles edge concerns and forwards HTTP traffic by path prefix.

```mermaid
sequenceDiagram
    participant C as Client (Android / Web)
    participant G as API Gateway
    participant S as Domain Service (identity / catalog / library / file)

    C->>G: POST /api/v1/library/playlists<br/>Authorization: Bearer <jwt><br/>{ "name": "Late Night" }
    Note over G: 1. Rate limit (per IP / user)<br/>2. Verify JWT signature & expiry (JWKS)<br/>3. Strip client X-User-*, inject trusted X-User-Id<br/>4. Route /api/v1/library/** -> library
    G->>S: Forward raw HTTP request + trusted headers
    Note over S: 1. Read X-User-Id<br/>2. Parse JSON & run @Valid<br/>3. Execute business logic & DB write<br/>4. Return raw DTO (2xx) or ApiError (4xx/5xx)
    S-->>G: HTTP 201 Created + JSON body
    G-->>C: Stream status, headers, and body untouched
```

### Why this matters
- **Zero gateway churn:** Adding or modifying endpoints in `identity`, `catalog`, `library`, or `file` requires no changes to `gateway`.
- **No double serialization:** The gateway does not buffer, deserialize, and re-serialize every response payload, preserving low latency, low memory overhead, and streaming support.
- **Clear ownership:** Input validation (`@Valid`), domain exceptions, and HTTP status codes live in the service that owns the data.

---

## 2. HTTP Response Contract

### Success (`2xx`) — Raw DTOs (No Envelope)

HTTP status codes already communicate success. Do not wrap `2xx` responses in `{ "success": true, "status": 200, "data": ... }`.

- **Single resource (`200 OK` / `201 Created`):**
  ```json
  {
    "id": "pl_123",
    "name": "Late Night",
    "trackCount": 12,
    "createdAt": "2026-12-09T17:15:00Z"
  }
  ```

- **Paginated collection (`200 OK`):**
  Use a consistent `PageResponse<T>` for list endpoints:
  ```json
  {
    "items": [
      { "id": "pl_123", "name": "Late Night", "trackCount": 12 }
    ],
    "nextCursor": "eyJpZCI6MTJ9",
    "hasMore": true
  }
  ```

- **No-body success (`204 No Content`):**
  Used for `DELETE` or state-toggle actions that return no payload.

### Errors (`4xx` / `5xx`) — Single `ApiError` Pattern

Every error—whether from a domain service or from `gateway`—returns `Content-Type: application/json` with the exact same `ApiError` shape:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "One or more fields are invalid.",
  "errors": {
    "name": "must not be blank"
  }
}
```

#### Fields
| Field | Required | Purpose |
| :--- | :--- | :--- |
| `code` | Yes | Machine-readable enum for client branching (e.g., `VALIDATION_FAILED`, `TOKEN_EXPIRED`, `NOT_FOUND`) |
| `message` | Yes | Human-readable explanation of what went wrong |
| `errors` | Optional | Field-level validation map (`Map<String, String>`), omitted when empty/not applicable |

> **Rule:** Never return HTTP `200 OK` with an error payload. Always use accurate HTTP status codes (`400`, `401`, `403`, `404`, `409`, `429`, `500`, `503`).

---

## 3. Shared `kyoku-web-common` Module

Create a small internal Gradle library (`kyoku-web-common`) imported by `identity`, `catalog`, `library`, `file`, and `gateway`. Keep it strictly limited to HTTP contract primitives—no database entities or business logic.

### Suggested Package Layout
```text
kyoku-web-common/
└── src/main/kotlin/com/kyoku/web/
    ├── PageResponse.kt
    ├── ApiError.kt
    ├── ErrorCode.kt
    ├── KyokuException.kt
    └── GlobalExceptionHandler.kt
```

### Core Primitives (Kotlin / Spring Boot 3+)

#### `PageResponse.kt`
```kotlin
package com.kyoku.web

data class PageResponse<T>(
    val items: List<T>,
    val nextCursor: String? = null,
    val hasMore: Boolean = nextCursor != null,
)
```

#### `ApiError.kt`, `ErrorCode.kt` & `KyokuException.kt`
```kotlin
package com.kyoku.web

import com.fasterxml.jackson.annotation.JsonInclude
import org.springframework.http.HttpStatus

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ApiError(
    val code: String,
    val message: String,
    val errors: Map<String, String>? = null,
)

enum class ErrorCode(val status: HttpStatus) {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED),
    FORBIDDEN(HttpStatus.FORBIDDEN),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    CONFLICT(HttpStatus.CONFLICT),
    RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE),
}

open class KyokuException(
    val errorCode: ErrorCode,
    override val message: String,
    val fieldErrors: Map<String, String>? = null,
) : RuntimeException(message)
```

#### `GlobalExceptionHandler.kt` (Spring MVC services)
```kotlin
package com.kyoku.web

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
            ApiError(code = ErrorCode.NOT_FOUND.name, message = "Resource not found.")
        )

    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun handleMethodNotAllowed(): ResponseEntity<ApiError> =
        ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(
            ApiError(code = ErrorCode.VALIDATION_FAILED.name, message = "HTTP method not allowed.")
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
```

---

## 4. Gateway Edge Errors

Because `gateway` is reactive (Spring Cloud Gateway / WebFlux), it imports `ApiError` and `ErrorCode` from `kyoku-web-common` and uses them in its WebFlux `ErrorWebExceptionHandler` for edge-only errors:

- **`401 Unauthorized` / `TOKEN_EXPIRED` or `UNAUTHORIZED`** — missing, invalid, or expired JWT.
- **`429 Too Many Requests` / `RATE_LIMITED`** — rate limit exceeded.
- **`503 Service Unavailable` / `SERVICE_UNAVAILABLE`** — downstream service unreachable.

All other responses are streamed directly from the downstream service without inspection or modification.

---

## 5. Client-Side Handling (Single-Object Ergonomics)

Clients still get a clean, uniform sealed type without server-side wrapper bloat:

```kotlin
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Failure(val status: Int, val code: String, val message: String, val errors: Map<String, String> = emptyMap()) : ApiResult<Nothing>
}
```

A single shared `safeApiCall` helper (in Retrofit/Ktor) maps:
- `response.isSuccessful` (`2xx`) → `ApiResult.Success(body)`
- Non-`2xx` → parses `ApiError` from `errorBody` → `ApiResult.Failure(...)`

---

## 6. Migration Checklist

- [ ] Create `kyoku-web-common` Gradle module with `PageResponse`, `ApiError`, `ErrorCode`, `KyokuException`, and `GlobalExceptionHandler`.
- [ ] Update `gateway` to use prefix routing (`/api/v1/identity/**`, `/api/v1/catalog/**`, `/api/v1/library/**`, `/api/v1/file/**`) and return `ApiError` for `401` / `429` / `503`.
- [ ] Migrate domain controllers service-by-service to return raw DTOs (`ResponseEntity<T>` or `T`) and throw `KyokuException` on domain errors instead of returning `ResponseWrapper`.
- [ ] Update client network layer to deserialize raw `2xx` DTOs and parse `ApiError` on non-`2xx`.
- [ ] Remove legacy `ResponseWrapper` classes once all endpoints and clients are migrated.
