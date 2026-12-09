# Migration Guide: `userId` from `BIGINT` (`Long`) to `UUID`

Currently, Kyoku generates `User.id` as a sequential MySQL `BIGINT AUTO_INCREMENT` and propagates it as `BIGINT` / `Long` across MySQL, MongoDB, gRPC, and REST APIs.

This guide covers migrating `userId` to **UUID** across all databases, init scripts, and service boundaries.

---

## 1. Recommended UUID Format & Storage

### Generation: Use **UUIDv7** (Time-Ordered)
- Standard `UUID.randomUUID()` (UUIDv4) is completely random, which causes **B-tree page splits and index fragmentation** in MySQL InnoDB primary keys.
- **UUIDv7** embeds a millisecond timestamp in the first 48 bits, giving you:
  - Sequential insert performance like `AUTO_INCREMENT`
  - Global uniqueness without DB round-trips
  - Non-guessable IDs (no user enumeration like `/users/1`, `/users/2`)
- In Kotlin/JVM, use `com.fasterxml.uuid:java-uuid-generator` (`Generators.timeBasedEpochGenerator().generate()`) or `uuid-creator` (`UuidCreator.getTimeOrderedEpoch()`).

### MySQL Column Type: `CHAR(36)` vs `BINARY(16)`

| Option | Storage Size | Readability in SQL | Hibernate / JPA Setup |
|---|---|---|---|
| **`CHAR(36)`** *(simplest)* | 36 bytes (ascii) | Directly readable (`'0194e1a2-...'`) | `@JdbcTypeCode(SqlTypes.CHAR)` on `UUID` |
| **`BINARY(16)`** *(most compact)* | 16 bytes | Needs `BIN_TO_UUID(id)` in queries | Default Hibernate 6 `UUID` mapping |

> **Recommendation:** Use **`CHAR(36)`** (with `CHARACTER SET ascii COLLATE ascii_bin`) if you value easy debugging in SQL consoles, or **`BINARY(16)`** if you want half the index size at scale. The SQL snippets below use **`CHAR(36)`** for clarity; swap to `BINARY(16)` if you prefer compact binary storage.

---

## 2. Database Schema Changes

### A. `USER` Database — [01_user_db.sql](../../kyoku-docker/mysql/user/sql/01_user_db.sql)

Change `User.id` (remove `AUTO_INCREMENT`) and `UserJWTToken.user_id`:

```sql
CREATE TABLE IF NOT EXISTS `User` (
    id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    user_type_id INT NOT NULL,
    email VARCHAR(320) NOT NULL,
    username VARCHAR(320) NOT NULL,
    display_name VARCHAR(320) NOT NULL,
    password_hash VARCHAR(700) NOT NULL,
    profile_pic VARCHAR(700) DEFAULT NULL,
    birth_date DATE DEFAULT NULL,
    country_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    --
    UNIQUE KEY uq_user_type_email (user_type_id, email),
    INDEX idx_email (email),
    INDEX idx_user_type_id (user_type_id),
    CONSTRAINT fk_user_user_type FOREIGN KEY (user_type_id) REFERENCES UserType (id) ON DELETE RESTRICT,
    CONSTRAINT fk_user_country FOREIGN KEY (country_id) REFERENCES Country (id) ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS UserJWTToken (
    user_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    refresh_token VARCHAR(1000) NOT NULL,
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_token FOREIGN KEY (user_id) REFERENCES `User` (id) ON DELETE CASCADE
);
```

*(Bonus fix included above: `ON DELETE RESTRICT` on `fk_user_user_type` and `fk_user_country` so deleting a lookup row doesn't wipe users.)*

---

### B. `library_db` (MongoDB) — Replaces Retired `PLAYLIST` & `ACTIVITY` DBs

> **Note:** Per [architecture.md](../../system-design/architecture.md), the legacy `PLAYLIST` and `ACTIVITY` MySQL databases and the old `activity_db` MongoDB database are **retired** and consolidated into MongoDB `library_db` (`playlists`, `user_library`, `play_history`), owned exclusively by the `library` service. Do not migrate the retired `01_playlist_db.sql`, `01_activity_db.sql`, or `activity_db` scripts.

In `library_db` collections (`playlists`, `user_library`, `play_history`), store `userId` as a UUID `string` with `$jsonSchema` validation:

```javascript
userId: {
    bsonType: "string",
    pattern: "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
    description: "User ID must be a UUID string and is required"
}
```

---

## 3. Application & Contract Changes

1. **JPA Entities (`identity`):**
   - Replace `@GeneratedValue(strategy = GenerationType.IDENTITY)` + `val id: Long = 0` with:
     ```kotlin
     @Id
     @JdbcTypeCode(SqlTypes.CHAR)
     @Column(name = "id", length = 36, nullable = false, updatable = false)
     val id: UUID = UuidCreator.getTimeOrderedEpoch()
     ```
2. **JWT & Gateway (`gateway-jwks-auth-flow.md`):**
   - `identity` sets `sub = user.id.toString()` in the Access JWT.
   - `gateway` forwards `X-User-Id: <uuid-string>` to downstream services.
3. **gRPC / Protobuf:**
   - Change `int64 user_id` fields to `string user_id` across `.proto` definitions.
4. **Redis Keys:**
   - Update any user-keyed cache entries from `user:<long>` to `user:<uuid>` (and flush old keys on deploy).
5. **Song Streaming (`catalog`):**
   - Update `SongStreamService` to derive the HMAC `uid` from `X-User-Id` (`sha256(userId)[0..15]`) instead of `email`.
6. **Client:**
   - Treat `userId` as `String` (UUID) instead of `Long` in any response models (e.g., `/api/v1/identity/me`).

---

## 4. Rollout Strategy

### Option A: Fresh / Dev Environment (No Production Data)
1. Update the `USER` MySQL schema (`01_user_db.sql`) and initialize MongoDB `library_db` with UUID `userId` schemas.
2. Recreate the Docker volumes for `USER` MySQL and MongoDB `library_db` so the updated init scripts run cleanly.
3. Deploy the updated services.

### Option B: Existing Production Data (Zero-Downtime Expand & Contract)
If you already have live users you must preserve:
1. **Expand:** Add a nullable `uuid CHAR(36)` column to `User` and `user_uuid CHAR(36)` to `UserJWTToken`, and migrate user data into `library_db` keyed by `userId` (UUID).
2. **Backfill:** Populate `User.uuid = UUID()` for every existing row, then join/update `UserJWTToken.user_uuid` and backfill `library_db` documents using the old `BIGINT` IDs.
3. **Dual-write:** Update services to write both `user_id` and `user_uuid`, and switch JWT `sub` to `uuid`.
4. **Contract:** Drop old `BIGINT` foreign keys/columns and promote `uuid` / `user_uuid` to `PRIMARY KEY` (`id` / `user_id`).
