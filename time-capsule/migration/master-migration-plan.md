# Kyoku Backend Master Migration Plan (Step-by-Step)

**Target Architecture:** [system-design/architecture.md](../../system-design/architecture.md)  
**Detailed Specs:**
- [API Response & Thin-Gateway Contract](./api-response-and-gateway-contract.md)
- [Gateway JWKS Auth Flow](./gateway-jwks-auth-flow.md)
- [User ID `Long` → `UUID` Migration](./user-id-long-to-uuid.md)

Every cross-step dependency below is marked with an explicit `TODO` containing the exact file/contract change needed and which step unblocks it, so you can verify each step's code cleanly as you go.

---

## Migration Overview

```mermaid
flowchart LR
    S1["Step 1<br/>SQL Files + web-common"] --> S2["Step 2<br/>identity (auth + user)"]
    S2 --> S3["Step 3<br/>library (playlist)"]
    S3 --> S4["Step 4<br/>catalog + local MongoDB Atlas"]
    S4 --> S5["Step 5<br/>Remove file + delegate uploads"]
    S5 --> S6["Step 6<br/>notification hardening"]
    S6 --> S7["Step 7<br/>Thin gateway + drop validator"]
```

---

## Step 1 — Update SQL Files & Create `kyoku-web-common`

1. **Update `USER` DB (`kyoku-docker/mysql/user/sql/01_user_db.sql`):**
   - Change `User.id` from `BIGINT AUTO_INCREMENT` to `CHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY`.
   - Change `fk_user_user_type` and `fk_user_country` from `ON DELETE CASCADE` to `ON DELETE RESTRICT`.
   - Upgrade `UserJWTToken` to multi-device hashed storage (`id CHAR(36) PK`, `user_id CHAR(36) FK`, `token_hash CHAR(64)`, `expires_at DATETIME(3)`, `revoked_at DATETIME(3) NULL`).
   - Switch `TIMESTAMP` columns to `DATETIME(3)` and set explicit `utf8mb4` collation.
2. **Update `CONTENT` DB (`kyoku-docker/mysql/content/sql/01_content_db.sql` + seed scripts):**
   - Fix Linux MySQL case-sensitivity bugs (`REFERENCES Song (id)` instead of `SONG`, align `04/05/06` seed scripts and JPA `@Table` names).
   - Add missing indexes (`Song.title`, `SongInfo.popularity`, `Artist.followers`, `Album.popularity`, `Genre.popularity`).
3. **Create `kyoku-web-common` Gradle module** (per [api-response-and-gateway-contract.md](./api-response-and-gateway-contract.md)):
   - Add `PageResponse<T>`, `ApiError(code, message, errors?)`, `ErrorCode` (with `SERVICE_UNAVAILABLE`), `KyokuException`, and `GlobalExceptionHandler` (handling `KyokuException`, `400` validation/bad-request, `404`/`405`, and `500` with SLF4J logging).
4. **Create `kyoku-proto-common` Gradle module:**
   - Add internal `library` → `catalog` gRPC contract (batch song hydration + Spotify track matching) with consistent `package` names and `string user_id`.

**Verify:** Fresh `USER` and `CONTENT` MySQL containers initialize with zero SQL errors; `kyoku-web-common` and `kyoku-proto-common` compile cleanly.

---

## Step 2 — Merge `auth` + `user` → `identity`

*Note: `validator` is NOT merged into `identity`—JWT verification moves to `gateway` in Step 7 via JWKS. Here, `identity` signs `ES256` JWTs and exposes `/.well-known/jwks.json`.*

1. **Merge `auth` and `user` into `identity`:**
   - Single owner of `USER` DB and `id:*` Redis keys; delete the internal `auth` → `user` gRPC hop (eliminates the fire-and-forget `updatePassword` bug).
   - Migrate `EntityUser` to UUIDv7 using `Persistable<UUID>` or `@UuidGenerator(style = UuidGenerator.Style.TIME)` (prevents Hibernate `merge()` extra `SELECT` before `INSERT`).
   - Fix `BaseIdEntity` (`id: T? = null`).
2. **Asymmetric JWT + JWKS** (per [gateway-jwks-auth-flow.md](./gateway-jwks-auth-flow.md)):
   - Load persistent `ES256` private key + `kid` from secret/env.
   - Sign Access JWTs (10–15 min) with `sub = userId (UUID)`, `iss`, `aud = "kyoku-api"`, `jti`, `iat`, `exp` (no `email` or `userType`).
   - Expose `GET /.well-known/jwks.json`.
3. **REST controllers under `/api/v1/identity/**`:**
   - Return raw DTOs on `2xx` and throw `KyokuException` (`ApiError`) on errors.
   - Separate public routes (`/auth/login`, `/auth/signup`, `/auth/google`, `/auth/refresh`, `/auth/forgot-password/**`, `/auth/reset-password`, `/auth/verify-email`) from protected routes (`/me`, `/profile`, `/auth/logout`, `/auth/change-password` reading `X-User-Id`).
4. **Fix auth security bugs:**
   - Validate refresh tokens against hashed `UserJWTToken` DB rows with rotation, reuse detection, and revocation on logout/password reset.
   - Bind `/verify-email/state` to a per-flow nonce/PKCE verifier + atomic Redis `GETDEL`; key pending signups by `registrationId`.
   - Drop BCrypt cost from `15` to `10–12`, add password validation, and remove blocking `InetAddress.getByName`.
   - Harden forgot-password OTP (`SecureRandom`, `POST`, attempt cap, constant-time compare, store before publish) and Google OAuth (`email_verified`, `sub` binding, singleton verifier, preserve `profileUrl`).
   - Use a single JSON serializer in `id:*` Redis and preserve `profileUrl` on cache read.
   - Move `spring.mvc.log-request-details: true` to `application-dev.yml` (`false` in base `application.yml`) and redact `passwordHash` in `DtoUser.toString()`.
5. **Cross-step `TODO`s to leave in `identity`:**
   - `// TODO [Step 5 - File removal]: Add POST /api/v1/identity/me/avatar/upload-url using MinioClient to return a short-lived presigned PUT URL for profile pictures.`
   - `// TODO [Step 6 - Notification]: Mint email-verification token inside identity and pass verificationToken/verificationUrl in RabbitMQ NotificationPayload once notification drops JWTService.`

**Verify:** `identity` boots, serves `/.well-known/jwks.json`, issues valid `ES256` UUID JWTs, rotates hashed refresh tokens in `USER` DB, and returns `ApiError` on invalid requests.

---

## Step 3 — Build `library` Service (Merge `playlist`)

*Currently only `playlist` is implemented—migrate it into `library` (ready for future likes/follows/saved albums/history in the same service).*

1. **Create `library` owning MongoDB `library_db` and `lib:*` Redis:**
   - Remove all direct MySQL connections (`PLAYLIST` DB and `CONTENT` DB JDBC pools).
   - Model `playlists` collection with `userId: String` (UUID), ordered `songIds: List<Long>` (preserves track order), `spotifyPlaylistId`, and unique index on `(userId, spotifyPlaylistId)` for non-forced imports.
   - Use `@EnableMongoAuditing` (`createdAt`/`updatedAt`) and a single JSON serializer in `lib:*` Redis (fixes Jackson→Gson `Date` crash).
2. **REST controllers under `/api/v1/library/**`:**
   - Expose playlist endpoints (`POST /playlists/import`, `GET /playlists`, `POST/PATCH/DELETE /playlists/{id}`) reading `X-User-Id` directly from header, returning raw DTOs / `ApiError`.
   - Fix Spotify artist comma-splitting (`"Tyler, The Creator"`) and validate `spotifyPlaylistId` length/format.
3. **Cross-step `TODO`s to leave in `library`:**
   - `// TODO [Step 4 - Local MongoDB Atlas]: Point spring.data.mongodb.uri to local MongoDB Atlas library_db once container is running and verify playlist CRUD + unique (userId, spotifyPlaylistId) index.`
   - `// TODO [Step 4 - Catalog gRPC]: Wire kyoku-proto-common gRPC client to catalog for matchSongs() and getSongsByIds() hydration; remove temporary stub/fallback once catalog is up.`
   - `// TODO [Step 5 - File removal]: Add POST /api/v1/library/playlists/{id}/cover/upload-url (verify X-User-Id owns playlist, return MinIO presigned PUT URL).`

**Verify:** `library` compiles cleanly with zero MySQL dependencies and all controller/service logic wired against `library_db` repositories and `kyoku-proto-common` client interfaces.

---

## Step 4 — Build `catalog` (`content` + `search`) + Local MongoDB Atlas Setup

1. **Set up Local MongoDB Atlas (`library_db`) & start it:**
   - Provision local MongoDB Atlas (`mongodb/mongodb-atlas-local`) in `kyoku-docker/docker-compose.yml` on `127.0.0.1` + `db-network`, initialize `library_db` (`playlists`, `user_library`, `play_history`) with UUID `userId` `$jsonSchema` and indexes.
   - Start MongoDB + `library` so you can verify `library` live.
2. **Merge `content` and `search` into `catalog`:**
   - Single owner of `CONTENT` DB, Elasticsearch, and `cat:*` Redis keys.
   - Expose HTTP REST controllers under `/api/v1/catalog/**` (genres, artists, songs, search, `GET /songs/{id}/stream-url`) returning raw DTOs / `ApiError`.
   - Expose internal gRPC server (`kyoku-proto-common`) for `library` → `catalog` (`matchSongs` + `getSongsByIds`), with gRPC reflection disabled.
3. **Fix `content` & `search` bugs:**
   - Fix `GrpcGenreService` `dto.poster` bug and descending genre popularity sort.
   - Update `SongStreamService`: derive HMAC `uid` from `X-User-Id` (UUID) instead of `email`, percent-encode path segments (fixes `#`/special-char songs like row `60019`), validate `mediaTokenSecret` at startup, and cache `songId → master_playlist` in `cat:*` Redis.
   - Fix `importArtist` bugs (no `onError`+`onCompleted`, nullable `cover`, pagination past 31, filter `excludeList` on `name.keyword`).
   - Fix Elasticsearch setup (`number_of_replicas: 0`, restore `refresh_interval: "1s"`, fix `artist/import_data.py` country mismatch + error-unpacking crash).
   - Standardize on one Redis JSON serializer; remove `setEnableTransactionSupport(true)` and global `ObjectMapper` override.
4. **Resolve Step 3 `TODO`s:**
   - Connect `library` to local MongoDB Atlas `library_db` and `catalog`'s internal gRPC server; verify end-to-end Spotify import + song hydration live.

**Verify:** Local MongoDB Atlas, `catalog`, and `library` are all running; `GET /api/v1/catalog/genres`, search, `GET /api/v1/catalog/songs/{id}/stream-url`, and `POST /api/v1/library/playlists/import` all work live.

---

## Step 5 — Remove `file` Service & Delegate Uploads

1. **Delegate authenticated uploads to owning services (resolves Step 2 & Step 3 `TODO`s):**
   - `identity`: implement `POST /api/v1/identity/me/avatar/upload-url` returning a short-lived MinIO presigned `PUT` URL (validating content-type & max file size).
   - `library`: implement `POST /api/v1/library/playlists/{id}/cover/upload-url` (checks `X-User-Id` owns playlist, returns MinIO presigned `PUT` URL).
2. **Keep public static files on `kyoku-static-nginx`:**
   - Public images and static HTML pages continue serving directly from `kyoku-static-nginx` → MinIO `cdn` bucket (zero JVM involvement).
3. **Delete `file` service:**
   - Remove the `file` Gradle module (eliminates the ~1.12 GB Ehcache double-allocation leak and legacy split-bucket config) and remove `file` from [system-design/architecture.md](../../system-design/architecture.md).

**Verify:** Presigned upload URLs work from `identity` and `library` directly to MinIO; public images continue serving via `kyoku-static-nginx`; `file` service is gone.

---

## Step 6 — Update `notification` Service

1. **Remove JWT minting from `notification` (resolves Step 2 `TODO`):**
   - Delete `JWTService.kt`, `jjwt` dependencies, and `auth.jwt.verify-mail.secret` from `notification`.
   - Update `identity` to mint the email-verification token/URL and pass it in the RabbitMQ payload; `notification` only renders templates.
2. **Harden RabbitMQ & SMTP:**
   - Configure Dead-Letter Exchange/Queue (DLX/DLQ) + bounded retry + `TypePrecedence.INFERRED` on `Jackson2JsonMessageConverter`.
   - Stop swallowing `MailException` in `JavaMailService` (rethrow transient failures for retry instead of ACKing lost emails).
   - HTML-escape all dynamic template variables (`username`, `code`, `endpoint`, `token`) and enforce `mail.smtp.starttls.required = true` + `ssl.checkserveridentity = true`.
   - Remove hardcoded fake Welcome Back stats (`234 songs, 12 playlists, 89 hours`) and remove unused `spring-boot-starter-web`.

**Verify:** Signup/forgot-password emails send via RabbitMQ without `notification` holding any JWT secret; simulated SMTP failure routes to retry/DLQ instead of silent ACK.

---

## Step 7 — Set Up Thin `gateway` & Retire `validator`

1. **Configure OAuth2 Resource Server in `gateway`** (per [gateway-jwks-auth-flow.md](./gateway-jwks-auth-flow.md)):
   - Point `jwk-set-uri` at `identity`'s `/.well-known/jwks.json` and validate `iss` + `aud = "kyoku-api"`.
   - Add custom `ServerAuthenticationEntryPoint` returning `ApiError` (`TOKEN_EXPIRED` vs `UNAUTHORIZED`).
   - Add `GlobalFilter` to strip client-sent `X-User-*` headers and inject trusted `X-User-Id` from `jwt.subject`.
2. **Deny-by-default routing & strip business logic:**
   - `permitAll()` **only** for explicit public auth endpoints (`/api/v1/identity/auth/login`, `/signup`, `/google`, `/refresh`, `/forgot-password/**`, `/reset-password`, `/verify-email`, `/.well-known/jwks.json`).
   - Delete `ValidationInterceptor`, `AuthInterceptor`, `GenreInterceptor`, `PlaylistInterceptor`, `SongInterceptor`, `RequestBodyExtractor`, `AppConfig` `routes[i]` bindings, and all gRPC stubs/protos from `gateway`.
   - Configure 3 clean prefix routes: `/api/v1/identity/**`, `/api/v1/catalog/**`, `/api/v1/library/**`.
   - Wire reactive Redis rate limiting (`gw:*`, keyed by IP / `X-User-Id`), `globalcors`, max body size, and `ErrorWebExceptionHandler` returning `ApiError` for `401` / `429` / `503`.
3. **Delete `validator` service.**

**Verify:** Full end-to-end flow through `gateway` (login → protected `catalog`/`library` calls → expired token returns `401` `ApiError(code="TOKEN_EXPIRED")` → refresh → stream URL → `kyoku-media-nginx`) works with `validator` and `file` completely removed.
