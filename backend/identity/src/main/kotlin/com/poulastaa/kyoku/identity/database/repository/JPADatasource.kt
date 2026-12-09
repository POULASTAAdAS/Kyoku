package com.poulastaa.kyoku.identity.database.repository

import com.poulastaa.kyoku.identity.database.entity.EntityCountry
import com.poulastaa.kyoku.identity.database.entity.EntityJWTToken
import com.poulastaa.kyoku.identity.database.entity.EntityUser
import com.poulastaa.kyoku.identity.database.entity.EntityUserType
import com.poulastaa.kyoku.identity.utils.CountryId
import com.poulastaa.kyoku.identity.utils.TokenId
import com.poulastaa.kyoku.identity.utils.UserId
import com.poulastaa.kyoku.identity.utils.UserTypeId
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface UserTypeDataSource : JpaRepository<EntityUserType, UserTypeId> {
    fun findByTypeIgnoreCase(type: String): EntityUserType?
}

interface CountryDataSource : JpaRepository<EntityCountry, CountryId> {
    fun findByCodeIgnoreCase(code: String): EntityCountry?
}

interface UserDataSource : JpaRepository<EntityUser, UserId> {
    fun findByEmailIgnoreCaseAndUserTypeId(email: String, userTypeId: UserTypeId): EntityUser?
    fun existsByEmailIgnoreCaseAndUserTypeId(email: String, userTypeId: UserTypeId): Boolean
}

interface UserJWTTokenDataSource : JpaRepository<EntityJWTToken, TokenId> {
    fun findByTokenHash(tokenHash: String): EntityJWTToken?

    @Modifying
    @Query("UPDATE EntityJWTToken t SET t.revokedAt = :now WHERE t.userId = :userId AND t.revokedAt IS NULL")
    fun revokeAllActiveByUserId(userId: UserId, now: Instant): Int
}
