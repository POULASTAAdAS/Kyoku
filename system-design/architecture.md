# Kyoku System Architecture

High-level service and database architecture (single instance per service/store, with a single shared Redis instance for now).

> **Note on Redis:** In this setup, all services share a **single Redis instance** (using logical key prefixes). Ideally, `gateway`, `identity`, and `catalog` should each have their own dedicated Redis instance or ACL-isolated namespace in production.

## Architecture Diagram

```mermaid
flowchart TB
    %% Styling
    classDef client fill:#1e293b,stroke:#94a3b8,stroke-width:2px,color:#f8fafc
    classDef gateway fill:#1d4ed8,stroke:#60a5fa,stroke-width:2px,color:#eff6ff
    classDef service fill:#0f766e,stroke:#2dd4bf,stroke-width:2px,color:#f0fdfa
    classDef sql fill:#1e3a8a,stroke:#60a5fa,stroke-width:1.5px,color:#dbeafe
    classDef mongo fill:#14532d,stroke:#4ade80,stroke-width:1.5px,color:#dcfce7
    classDef infra fill:#581c87,stroke:#c084fc,stroke-width:1.5px,color:#f3e8ff
    classDef cache fill:#7c2d12,stroke:#fb923c,stroke-width:2px,color:#ffedd5
    classDef media fill:#9d174d,stroke:#f472b6,stroke-width:2px,color:#fdf2f8

    Client["Kyoku App (Client)"]:::client

    %% Edge + Shared Cache row
    NGINX["Media Nginx<br/>(HLS / Audio Streaming<br/>HMAC Signed-URL Auth)"]:::media
    STATIC_NGINX["Static Nginx (kyoku-static-nginx)<br/>(Public Images & Static Assets<br/>Edge / Cloudflare Cacheable)"]:::media
    GW["gateway<br/>(Routing + Rate Limit)"]:::gateway
    REDIS[("Shared Redis (Single Instance)<br/>gw: rate-limit | id: OTP & JWTs<br/>cat: metadata | lib: cache")]:::cache

    Client -->|"Signed URL<br/>Audio Stream"| NGINX
    Client -->|"Public Images /<br/>Static Assets"| STATIC_NGINX
    Client -->|HTTPS API| GW
    GW -.-> REDIS

    %% Service + Owned DB columns (zero cross-DB lines)
    subgraph MediaCol["Streaming & File"]
        direction TB
        FILE["file<br/>(Authenticated Uploads &<br/>Presigned URLs)"]:::service
        MEDIA[("MinIO / Media Disk<br/>Audio & Images")]:::infra
        FILE --> MEDIA
    end

    subgraph CatalogCol["Catalog (Metadata)"]
        direction TB
        CAT["catalog<br/>(Metadata, Search,<br/>Signed Stream URLs)"]:::service
        MYSQL_CONTENT[("MySQL: CONTENT<br/>Song, Artist, Album,<br/>Genre, Country")]:::sql
        ES[("Elasticsearch<br/>Search Indices")]:::infra
        CAT --> MYSQL_CONTENT
        CAT --> ES
    end

    subgraph LibraryCol["Library (User Data)"]
        direction TB
        LIB["library<br/>(Playlists, Likes,<br/>Follows, History)"]:::service
        MONGO_LIB[("MongoDB: library_db<br/>playlists, user_library,<br/>play_history")]:::mongo
        LIB --> MONGO_LIB
    end

    subgraph IdentityCol["Identity"]
        direction TB
        ID["identity<br/>(Auth, Users, JWT)"]:::service
        MYSQL_USER[("MySQL: USER<br/>User, UserType,<br/>Country, UserJWTToken")]:::sql
        ID --> MYSQL_USER
    end

    subgraph NotifCol["Async Notifications"]
        direction TB
        RMQ[("RabbitMQ")]:::infra
        NOTIF["notification<br/>(Email / OTP / Push)"]:::service
        RMQ --> NOTIF
    end

    %% Edge to services
    NGINX --> MEDIA
    STATIC_NGINX --> MEDIA
    GW --> FILE
    GW --> CAT
    GW --> LIB
    GW --> ID

    %% Adjacent inter-service links
    LIB -->|gRPC metadata| CAT
    ID -->|events| RMQ
    LIB -.->|events| RMQ

    %% Shared Redis (upward dotted lines, never crossing DBs)
    CAT -.-> REDIS
    LIB -.-> REDIS
    ID -.-> REDIS
```

## Service & Database Ownership

| Service | Primary Data Store(s) | Shared Infra | Responsibility |
| :--- | :--- | :--- | :--- |
| **`gateway`** | None | Redis (`gw:*`) | Routing, JWT validation, Bucket4j rate-limiting. |
| **`identity`** | MySQL `USER` | Redis (`id:*`), RabbitMQ (pub) | Owns user accounts, roles, and JWT tokens. |
| **`catalog`** | MySQL `CONTENT`, Elasticsearch | Redis (`cat:*`) | **Serves catalog metadata** (songs, artists, albums, genres), search, and generates HMAC-signed streaming URLs. |
| **`library`** | MongoDB `library_db` | Redis (`lib:*`), RabbitMQ (pub) | **Saves all user data** (playlists, likes, follows, saved albums, pinned items, play history). Fetches metadata via gRPC from `catalog`. |
| **`file`** | MinIO / Media Disk | None | Handles authenticated image/media uploads (profile pics, playlist covers, artwork) and presigned URLs. |
| **`Static Nginx`** | MinIO / Media Disk (read-only) | None | Serves public images and static HTML/assets directly (`kyoku-static-nginx`), preserving Nginx/Cloudflare edge caching without routing public reads through `gateway` or `file`. |
| **`Media Nginx`** | MinIO / Media Disk (read-only) | None | Streams audio directly to the client after verifying HMAC-signed URLs (`media_auth.js`), keeping heavy media bytes off the API services. |
| **`notification`** | None | RabbitMQ (sub) | Stateless consumer for emails, OTP delivery, and notifications. |

## Streaming & File Flows
1. **Audio Streaming:** `Client` → `gateway` → `catalog` (returns HMAC-signed URL) → `Client` streams audio directly from `Media Nginx` → `MinIO / Media Disk`.
2. **Authenticated Uploads:** `Client` → `gateway` (`/api/v1/file/**`) → `file` → `MinIO / Media Disk`.
3. **Public Static Assets / Images:** `Client` → `Static Nginx` (`kyoku-static-nginx`) → `MinIO / Media Disk` (cached at edge).

## Key Rules
1. **No cross-service DB access:** Each database is read and written exclusively by its owning service.
2. **MySQL stays split:** `USER` and `CONTENT` remain separate databases; old `PLAYLIST` and `ACTIVITY` MySQL DBs are retired in favor of MongoDB `library_db`.
3. **Single Redis (temporary):** All services point to one Redis instance for simplicity now, separated by key prefix (`gw:`, `id:`, `cat:`, `lib:`).
