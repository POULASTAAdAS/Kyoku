package com.poulastaa.kyoku.identity.database.entity

import com.github.f4b6a3.uuid.UuidCreator
import com.poulastaa.kyoku.identity.utils.TokenId
import com.poulastaa.kyoku.identity.utils.UserId
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Index
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant

@Entity
@Table(
    name = "UserJWTToken",
    indexes = [
        Index(columnList = "user_id", name = "idx_user_jwt_token_user_id"),
        Index(columnList = "expires_at", name = "idx_user_jwt_token_expires_at"),
    ],
    uniqueConstraints = [
        UniqueConstraint(
            columnNames = ["token_hash"],
            name = "uq_user_jwt_token_hash",
        ),
    ],
)
class EntityJWTToken(
    id: TokenId = UuidCreator.getTimeOrderedEpoch(),

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_id", length = 36, nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    var userId: UserId,

    @Column(name = "token_hash", length = 64, nullable = false, updatable = false, columnDefinition = "CHAR(64)")
    var tokenHash: String,

    @Column(name = "expires_at", nullable = false)
    var expiresAt: Instant,

    @Column(name = "revoked_at", nullable = true)
    var revokedAt: Instant? = null,
) : BaseUuidEntity(id) {
    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    var createdAt: Instant? = null
}
