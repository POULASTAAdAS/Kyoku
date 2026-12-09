# Gateway Authentication Flow: Asymmetric JWT + JWKS (Zero Custom JWT Code)

This document describes the target authentication architecture for **Kyoku**, replacing the standalone `validator` microservice and custom `ValidationFilter` in `gateway` with **asymmetric JWTs (`ES256`/`RS256`)**, a standard **JWKS** endpoint on `identity`, and **Spring Security OAuth2 Resource Server** on `gateway`.

> **Prerequisite:** See [user-id-long-to-uuid.md](./user-id-long-to-uuid.md) for migrating `userId` from `BIGINT` to `UUID`.

---

## 1. Why This Approach Works

With **symmetric keys (`HS256`)**, every service that verifies a token must hold the same signing secret—which means any verifier can also forge tokens, or you end up introducing a separate `validator` hop on every request.

With **asymmetric keys (`ES256` or `RS256`)**:

1. **`identity`** keeps the **Private Key** (used *only* to sign Access JWTs) and puts **only `sub = userId` (UUID)** plus standard `iss`, `aud`, `iat`, `exp` in the claims—**no `email` (PII) and no `userType` needed downstream**.
2. **`identity`** exposes the **Public Key** at `GET /.well-known/jwks.json` (used *only* to verify signatures; cannot forge tokens).
3. **`gateway`** uses Spring Security's standard `spring-boot-starter-oauth2-resource-server` (~15 lines of config, zero custom JWT parser, zero network hop per request). It fetches and caches the public key from JWKS in memory.
4. **On every protected request:**
   - **Bad / expired token** → `gateway` immediately returns `401 Unauthorized` (with a clear expired indicator so the client refreshes).
   - **Valid token** → `gateway` strips any client-sent `X-User-*` headers, attaches the trusted `X-User-Id` header from `sub` (or forwards the verified JWT), and routes the request downstream.

---

## 2. End-to-End Flow Diagram

```mermaid
sequenceDiagram
    autonumber
    participant Client as Mobile / Web Client
    participant GW as API Gateway<br/>(Spring Security Resource Server)
    participant ID as identity Service<br/>(Holds Private Key)
    participant Core as Downstream Service<br/>(catalog / library / file)

    rect rgb(30, 41, 59)
    Note over GW,ID: Phase 1 — Startup / Key Discovery (Happens Once, Cached in Memory)
    GW->>ID: GET /.well-known/jwks.json
    ID-->>GW: 200 OK { keys: [{ kty: "EC", kid: "key-2026-01", x: "...", y: "..." }] }
    Note over GW: Public key cached in RAM.<br/>Zero network calls to identity on normal requests.
    end

    rect rgb(30, 58, 45)
    Note over Client,ID: Phase 2 — Login / Token Issuance
    Client->>GW: POST /api/v1/identity/auth/login (email + password)
    Note over GW: Public route (permitAll) — no JWT check
    GW->>ID: Forward login request
    ID->>ID: Verify password & load user
    ID->>ID: Sign Access JWT with Private Key (ES256)<br/>Claims: { sub: "<userId-uuid>", iss, aud: "kyoku-api", iat, exp: +15m }
    ID-->>Client: 200 OK { accessToken, refreshToken }
    end

    rect rgb(45, 38, 65)
    Note over Client,Core: Phase 3 — Protected Request (Happy Path — ~0.1ms Local Verification)
    Client->>GW: POST /api/v1/library/playlists<br/>Authorization: Bearer <accessToken><br/>(Even if attacker adds X-User-Id: <victim-uuid>)
    GW->>GW: 1. Read JWT header (kid: "key-2026-01")
    GW->>GW: 2. Verify signature with cached Public Key + check exp
    GW->>GW: 3. Strip any client-sent X-User-* headers
    GW->>GW: 4. Inject trusted header from JWT:<br/>X-User-Id: <sub claim>
    GW->>Core: Forward request with trusted X-User-Id header
    Core->>Core: Read X-User-Id directly (no JWT parsing, no identity call)
    Core-->>Client: 201 Created { playlist }
    end

    rect rgb(65, 35, 35)
    Note over Client,ID: Phase 4 — Expired / Invalid Token & Refresh
    Client->>GW: GET /api/v1/library/playlists<br/>Authorization: Bearer <expiredToken>
    GW->>GW: Local exp check fails (no call to identity)
    GW-->>Client: 401 Unauthorized (application/json)<br/>{ code: "TOKEN_EXPIRED", message: "Access token has expired." }
    Client->>GW: POST /api/v1/identity/auth/refresh { refreshToken }
    GW->>ID: Forward to public refresh route
    ID->>ID: Validate & rotate refreshToken in DB/Redis
    ID-->>Client: 200 OK { newAccessToken, newRefreshToken }
    Client->>GW: Retry GET /api/v1/library/playlists with newAccessToken
    end
```

---

## 3. Step-by-Step Breakdown

### Step 1: Minimal Access JWT Format (`identity`)
When a user logs in or refreshes, `identity` signs a short-lived Access JWT (e.g., **10–15 minutes**) using its **Private Key** (`ES256` is preferred over `RS256` for smaller signatures and faster verification):

- **Header:**
  ```json
  {
    "alg": "ES256",
    "typ": "JWT",
    "kid": "key-2026-01"
  }
  ```
- **Payload (Claims):**
  ```json
  {
    "sub": "0194e1a2-7c3b-7d8e-9f10-2a3b4c5d6e7f",
    "iss": "https://auth.kyoku.app",
    "aud": "kyoku-api",
    "iat": 1733760000,
    "exp": 1733760900
  }
  ```

**Private Key Persistence (`identity`):**
- Do **not** generate the `ES256` keypair in memory on startup—every restart would invalidate all active Access JWTs.
- Load the signing private key from a mounted secret file or environment variable (PEM or JWK format) with an explicit `kid` (e.g., `JWT_PRIVATE_KEY_PEM` + `JWT_KEY_ID=key-2026-01`), and derive the public JWK served at `/.well-known/jwks.json` from it.

**Why no `email` or `userType` in the JWT?**
- **No PII in tokens:** JWT payloads are Base64-encoded, not encrypted. Keeping `email` out avoids leaking PII in logs, proxies, or client storage.
- **Immutable & globally unique:** `userId` (UUID) never changes even if the user updates their email, and uniquely identifies the user without needing `userType` to disambiguate `EMAIL` vs `GOOGLE` accounts.
- **Zero extra lookups downstream:** `catalog`, `library`, and `file` key all user data by `userId` directly—no `(email, userType) → userId` call to `identity`.
- **Song streaming `uid` update (`catalog`):** Because `email` is removed from the JWT, `catalog` receives `X-User-Id` (UUID) instead of `email`. Update `SongStreamService` to derive the HMAC `uid` from `X-User-Id` (e.g., `sha256(userId)[0..15]`) instead of `email.lowercase()`.
- *(Optional future addition)* If you add subscription tiers or admin roles later (`FREE`, `PREMIUM`, `ADMIN`), add a single `role`/`tier` claim and inject `X-User-Role` at `gateway`.

### Step 2: Public Key Discovery (`GET /.well-known/jwks.json`)
`identity` serves a standard JSON Web Key Set containing **only the public key(s)**:

```json
{
  "keys": [
    {
      "kty": "EC",
      "crv": "P-256",
      "use": "sig",
      "alg": "ES256",
      "kid": "key-2026-01",
      "x": "f83OJ3D2xF1Bg8vub9tLe1gHMzV76e8Tus9uPHvRVEU",
      "y": "x_FEzRu9m36HLN_tue659LNpXW6pCyStikYjKIWI5a0"
    }
  ]
}
```

### Step 3: Minimal `gateway` Configuration
Add `spring-boot-starter-oauth2-resource-server` to `gateway` and configure the JWKS URI:

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          jwk-set-uri: http://identity:8081/.well-known/jwks.json
```

```kotlin
@Bean
fun springSecurityFilterChain(
    http: ServerHttpSecurity,
    jwtDecoder: ReactiveJwtDecoder,
    jwtAuthenticationEntryPoint: ServerAuthenticationEntryPoint,
): SecurityWebFilterChain =
    http
        .csrf { it.disable() }
        .authorizeExchange {
            // Allowlist ONLY public endpoints. Authenticated identity routes
            // (GET /me, PATCH /profile, POST /auth/logout, POST /auth/change-password)
            // MUST remain protected.
            it.pathMatchers(
                "/api/v1/identity/auth/login",
                "/api/v1/identity/auth/signup",
                "/api/v1/identity/auth/google",
                "/api/v1/identity/auth/refresh",
                "/api/v1/identity/auth/forgot-password",
                "/api/v1/identity/auth/verify-email",
                "/.well-known/jwks.json",
            ).permitAll()
            it.anyExchange().authenticated()
        }
        .oauth2ResourceServer { oauth2 ->
            oauth2.jwt { it.jwtDecoder(jwtDecoder) }
            oauth2.authenticationEntryPoint(jwtAuthenticationEntryPoint)
        }
        .build()
```

#### Audience (`aud`) & Issuer (`iss`) Validation
Configure `ReactiveJwtDecoder` to validate both `iss` and `aud` so non-access tokens (e.g., password-reset or email-verification tokens) can never be accepted as API access tokens:

```kotlin
@Bean
fun jwtDecoder(@Value("\${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") jwkSetUri: String): ReactiveJwtDecoder {
    val decoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri).build()
    val withIssuer = JwtValidators.createDefaultWithIssuer("https://auth.kyoku.app")
    val withAudience = JwtClaimValidator<List<String>>("aud") { aud -> aud != null && aud.contains("kyoku-api") }
    decoder.setJwtValidator(DelegatingOAuth2TokenValidator(withIssuer, withAudience))
    return decoder
}
```

#### Custom `401` `ApiError` Entry Point
Spring Security's default OAuth2 Resource Server returns an empty body with only a `WWW-Authenticate` header on `401`, which contradicts [api-response-and-gateway-contract.md](./api-response-and-gateway-contract.md). Register a custom `ServerAuthenticationEntryPoint` that returns `application/json` with `ApiError` (`TOKEN_EXPIRED` vs. `UNAUTHORIZED`):

```kotlin
@Bean
fun jwtAuthenticationEntryPoint(objectMapper: ObjectMapper): ServerAuthenticationEntryPoint =
    ServerAuthenticationEntryPoint { exchange, ex ->
        val isExpired = ex.message?.contains("expired", ignoreCase = true) == true
        val errorCode = if (isExpired) ErrorCode.TOKEN_EXPIRED else ErrorCode.UNAUTHORIZED
        val error = ApiError(
            code = errorCode.name,
            message = if (isExpired) "Access token has expired." else "Authentication is required.",
        )
        val response = exchange.response
        response.statusCode = HttpStatus.UNAUTHORIZED
        response.headers.contentType = MediaType.APPLICATION_JSON
        val bytes = objectMapper.writeValueAsBytes(error)
        response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)))
    }
```

Spring Security handles JWKS fetching, in-memory key caching, signature verification, and `exp`/`nbf`/`iss`/`aud` checks automatically—keeping business logic completely out of `gateway`.

### Step 4: Header Stripping & Identity Forwarding
A lightweight `GlobalFilter` in `gateway` runs after authentication:
1. **Strips** any client-supplied `X-User-*` headers (preventing spoofing / IDOR).
2. **Injects** `X-User-Id` from `jwt.subject` (the user's UUID).
3. **Forwards** the request to downstream services.

> **Network boundary requirement:** Downstream services (`identity`, `catalog`, `library`, `file`) must only be reachable from `gateway` over a private network (not bound to `0.0.0.0`). If a downstream service is ever directly exposed, pass the `Authorization: Bearer <jwt>` header through and verify it with the same JWKS config.

---

## 4. Operational Edge Cases

### Key Rotation (Zero Downtime)
```mermaid
sequenceDiagram
    participant ID as identity
    participant GW as gateway

    Note over ID: 1. Generate new keypair (kid: "key-2026-02")<br/>2. Publish BOTH key-2026-01 & key-2026-02 in JWKS<br/>3. Start signing new tokens with key-2026-02
    GW->>GW: Sees token with unknown kid: "key-2026-02"
    GW->>ID: Automatically re-fetches /.well-known/jwks.json
    ID-->>GW: Returns both keys
    GW->>GW: Verifies old tokens with key-2026-01<br/>and new tokens with key-2026-02
    Note over ID: 4. After 15 min (max access token TTL),<br/>remove key-2026-01 from JWKS
```

### Logout & Password Reset (Revocation)
- **Standard approach:** Keep Access JWTs short-lived (**5–15 minutes**) and revoke/rotate **Refresh Tokens** in `identity` on logout or password reset.
- **Immediate revocation (optional):** Add a `jti` claim, write `revoked:<jti>` to Redis with TTL = remaining token lifetime on logout/password reset, and have `gateway` perform a fast Redis `EXISTS` check.

---

## 5. Client Impact

The switch to asymmetric JWTs + JWKS is **transparent to the client** (the client treats the access token as an opaque Bearer token and never calls `/.well-known/jwks.json`). Only minor contract checks apply:

1. **Refresh on `401 Unauthorized` (`TOKEN_EXPIRED`):** Trigger token refresh when `gateway` returns `401` with `ApiError` (`code: "TOKEN_EXPIRED"`).
2. **Save rotated refresh tokens:** Persist both the new `accessToken` and new `refreshToken` returned from `/refresh`, and force re-login if `/refresh` returns `401`.
3. **Stop sending `userId` in request bodies:** Endpoints that previously accepted client-supplied `userId` will read `X-User-Id` injected by `gateway`.

---

## 6. Comparison: Old vs. New

| Concern | Old Approach (`validator` + custom `ValidationFilter`) | New Approach (JWKS + Resource Server) |
|---|---|---|
| Business logic in `gateway` | Custom parsing, retries, error mapping | **None** — standard HTTP auth middleware |
| Extra network hop per request | Yes (`gateway` → `validator`) | **No** — local public-key verification in RAM |
| Expired token behavior | Retried 3× → `500 Internal Server Error` | Immediate `401 Unauthorized` |
| Shared secret blast radius | `auth`, `validator`, `notification` all share signing secret | Only `identity` holds the private key |
| Token payload | `email` (PII) + `userType` (needs extra DB lookup) | `sub = userId` (UUID, immutable, zero lookups) |
