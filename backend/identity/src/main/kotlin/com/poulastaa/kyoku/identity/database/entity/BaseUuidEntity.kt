package com.poulastaa.kyoku.identity.database.entity

import com.github.f4b6a3.uuid.UuidCreator
import jakarta.persistence.Column
import jakarta.persistence.Id
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.PostLoad
import jakarta.persistence.PostPersist
import jakarta.persistence.Transient
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.proxy.HibernateProxy
import org.hibernate.type.SqlTypes
import org.springframework.data.domain.Persistable
import java.util.UUID

/**
 * Base entity for tables using client-generated UUIDv7 primary keys stored as CHAR(36).
 * Implements [Persistable] so Spring Data JPA calls persist() (direct INSERT) instead of
 * merge() (extra SELECT + INSERT) when saving a newly constructed entity.
 */
@MappedSuperclass
abstract class BaseUuidEntity(
    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private val id: UUID = UuidCreator.getTimeOrderedEpoch(),
) : Persistable<UUID> {

    @Transient
    private var isNewEntity: Boolean = true

    override fun getId(): UUID = id

    override fun isNew(): Boolean = isNewEntity

    /** Marks the entity as existing after insert or load so subsequent save() calls perform an UPDATE. */
    @PostPersist
    @PostLoad
    fun markNotNew() {
        isNewEntity = false
    }

    final override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null) return false

        val oEffectiveClass =
            if (other is HibernateProxy) other.hibernateLazyInitializer.persistentClass else other.javaClass
        val thisEffectiveClass =
            if (this is HibernateProxy) this.hibernateLazyInitializer.persistentClass else this.javaClass

        if (thisEffectiveClass != oEffectiveClass) return false
        other as BaseUuidEntity

        return id == other.id
    }

    final override fun hashCode(): Int =
        if (this is HibernateProxy) this.hibernateLazyInitializer.persistentClass.hashCode()
        else javaClass.hashCode()
}
