# Auth Flow Security Issues (Warning)

> [!WARNING]
> The current authentication flow has **5 known security and DoS issues** that must be fixed before production release. Do not ship the current auth/notification implementation as-is.

---

## 1. `/email/verify-email/state` Polling Takeover
- **Issue:** Polling an unauthenticated endpoint with just an `email` lets an attacker poll a victim's email and steal the newly minted JWTs the moment the victim clicks the verification link.
- **Fix:**
  - **Standard:** Verification (`GET /verify-email?token=...`) only marks the account verified and redirects via deep link to the app, where the user logs in normally. Never return tokens from a polling endpoint.
  - **If cross-device auto-login is required:** Return a cryptographically random, single-use `verificationSessionId` (256-bit) **only** in the `POST /signup` response (never in the email), store `verify:session:<sha256(sessionId)>` in Redis (15 min TTL), and exchange it once via `POST /verify-email/exchange` using atomic `GETDEL`.

---

## 2. Pre-Verification Cache Overwrite
- **Issue:** Storing pending signup data in Redis keyed by `email` with a plain `SET` lets an attacker overwrite a victim's pending signup with the attacker's password before the victim clicks the verification link.
- **Fix:**
  - **Recommended (DB-backed):** Insert the user into MySQL `USER` immediately with `email_verified = false` (`UNIQUE(email)`), and store only the hashed verification token in Redis (`verify:token:<sha256(rawToken)> -> userId`, 15–30 min TTL). Never overwrite an existing unverified account's password on repeated signup; clean up stale unverified accounts on a schedule (e.g., 24h).
  - **If keeping Redis staging:** Use `SET pending:email:<email> <payload> NX EX 900` (`NX` prevents overwrite) and key verification lookups by `verify:token:<sha256(rawToken)>`, not by email.

---

## 3. Refresh Token Reuse Detection & Password-Reset Revocation
- **Issue:** Storing a single plaintext `refresh_token` per `user_id` breaks multi-device sessions, exposes live sessions on a DB leak, and cannot detect stolen token replay.
- **Fix:**
  - Use opaque 256-bit random refresh tokens stored as `SHA-256(token)` in a multi-device `refresh_tokens` table (`id`, `user_id`, `family_id`, `token_hash`, `device_id`, `expires_at`, `revoked_at`, `replaced_by_id`).
  - **Rotation + reuse detection on `/refresh`:** If an already-revoked token is presented, immediately revoke the entire `family_id` and return `401`.
  - **Password reset / change:** Revoke all active refresh tokens for the user (`UPDATE refresh_tokens SET revoked_at = NOW() WHERE user_id = ? AND revoked_at IS NULL`) and keep access tokens short-lived (5–15 min).

---

## 4. BCrypt Cost `15` → `10–12`
- **Issue:** BCrypt cost `15` takes ~2–4s of CPU per hash, making `/login` and `/signup` trivially DoS-able with a few concurrent requests.
- **Fix:**
  - Switch to `BCryptPasswordEncoder(12)` (~150–300ms) or `Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()` (Argon2id).
  - Wrap with Spring Security's `DelegatingPasswordEncoder` and `UserDetailsPasswordService` so existing cost-15 hashes still verify and are transparently re-hashed on next login.

---

## 5. Remove JWT Minting from `notification`
- **Issue:** Giving `notification` JWT signing keys violates least privilege and expands the blast radius if `notification` is compromised.
- **Fix:**
  - Only `identity` holds the private signing key and generates tokens.
  - For verification / password-reset emails, `identity` generates a 32-byte random opaque token (or 6-digit OTP), stores `SHA-256(token)` in Redis with TTL and purpose (`EMAIL_VERIFY` / `PASSWORD_RESET`), and publishes `{ email, template, verificationUrl / otp, expiresAt }` to RabbitMQ.
  - `notification` only consumes the event and sends the email—no JWT libraries, no signing keys, no auth logic.
