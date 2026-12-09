package com.poulastaa.kyoku.identity.database.entity

import com.github.f4b6a3.uuid.UuidCreator
import com.poulastaa.kyoku.identity.utils.UserId
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.ForeignKey
import jakarta.persistence.Index
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import java.time.Instant
import java.time.LocalDate

@Entity
@Table(
    name = "User",
    indexes = [
        Index(columnList = "email", name = "idx_email"),
        Index(columnList = "user_type_id", name = "idx_user_type_id"),
    ],
    uniqueConstraints = [
        UniqueConstraint(
            columnNames = ["user_type_id", "email"],
            name = "uq_user_type_email",
        ),
    ],
)
class EntityUser(
    id: UserId = UuidCreator.getTimeOrderedEpoch(),
) : BaseUuidEntity(id) {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "user_type_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_user_user_type"),
    )
    lateinit var userType: EntityUserType

    @Column(name = "email", nullable = false, length = 320)
    var email: String = ""

    @Column(name = "username", nullable = false, length = 320)
    var username: String = ""

    @Column(name = "display_name", nullable = false, length = 320)
    var displayName: String = ""

    @Column(name = "password_hash", nullable = false, length = 700)
    var passwordHash: String = ""

    @Column(name = "profile_pic", nullable = true, length = 700)
    var profilePicUrl: String? = null

    @Column(name = "birth_date", nullable = true)
    var birthDate: LocalDate? = null

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "country_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_user_country"),
    )
    lateinit var country: EntityCountry

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    var createdAt: Instant? = null

    @Column(name = "last_updated", nullable = false)
    @UpdateTimestamp
    var lastUpdated: Instant? = null
}
