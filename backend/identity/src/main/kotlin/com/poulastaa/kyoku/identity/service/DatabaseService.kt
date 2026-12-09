package com.poulastaa.kyoku.identity.service

import com.poulastaa.common.response.ErrorCode
import com.poulastaa.common.response.KyokuException
import com.poulastaa.kyoku.identity.database.entity.EntityCountry
import com.poulastaa.kyoku.identity.database.entity.EntityJWTToken
import com.poulastaa.kyoku.identity.database.entity.EntityUser
import com.poulastaa.kyoku.identity.database.entity.EntityUserType
import com.poulastaa.kyoku.identity.database.repository.CountryDataSource
import com.poulastaa.kyoku.identity.database.repository.UserDataSource
import com.poulastaa.kyoku.identity.database.repository.UserJWTTokenDataSource
import com.poulastaa.kyoku.identity.database.repository.UserTypeDataSource
import com.poulastaa.kyoku.identity.model.dto.DtoUser
import com.poulastaa.kyoku.identity.model.dto.UserType
import com.poulastaa.kyoku.identity.utils.UserId
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate

@Service
class DatabaseService(
    private val userDataSource: UserDataSource,
    private val userTypeDataSource: UserTypeDataSource,
    private val countryDataSource: CountryDataSource,
    private val jwtTokenDataSource: UserJWTTokenDataSource,
) {
    @Transactional(readOnly = true)
    fun findUserById(userId: UserId): DtoUser? = userDataSource.findById(userId).orElse(null)?.toDto()

    @Transactional(readOnly = true)
    fun findUserByEmailAndType(
        email: String,
        userType: UserType,
    ): DtoUser? {
        val typeEntity = getUserType(userType)
        return userDataSource.findByEmailIgnoreCaseAndUserTypeId(email, typeEntity.id!!)?.toDto()
    }

    @Transactional(readOnly = true)
    fun existsByEmailAndType(
        email: String,
        userType: UserType,
    ): Boolean {
        val typeEntity = getUserType(userType)
        return userDataSource.existsByEmailIgnoreCaseAndUserTypeId(email, typeEntity.id!!)
    }

    @Transactional
    fun createUser(
        userType: UserType,
        email: String,
        username: String,
        displayName: String,
        passwordHash: String,
        countryCode: String,
        profileUrl: String? = null,
        birthDate: LocalDate? = null,
    ): DtoUser {
        val typeEntity = getUserType(userType)
        val countryEntity = getCountry(countryCode)

        val entity = EntityUser().apply {
            this.userType = typeEntity
            this.email = email.lowercase()
            this.username = username
            this.displayName = displayName
            this.passwordHash = passwordHash
            this.profilePicUrl = profileUrl
            this.birthDate = birthDate
            this.country = countryEntity
        }
        return userDataSource.save(entity).toDto()
    }

    @Transactional
    fun updatePassword(userId: UserId, newPasswordHash: String) {
        val user = userDataSource.findById(userId).orElseThrow {
            KyokuException(ErrorCode.NOT_FOUND, "User not found.")
        }
        user.passwordHash = newPasswordHash
        userDataSource.save(user)
    }

    @Transactional
    fun updateProfile(
        userId: UserId,
        displayName: String?,
        username: String?,
        birthDate: LocalDate?,
        countryCode: String?,
    ): DtoUser {
        val user = userDataSource.findById(userId).orElseThrow {
            KyokuException(ErrorCode.NOT_FOUND, "User not found.")
        }
        displayName?.let { user.displayName = it }
        username?.let { user.username = it }
        birthDate?.let { user.birthDate = it }
        countryCode?.let { user.country = getCountry(it) }
        return userDataSource.save(user).toDto()
    }

    @Transactional
    fun saveRefreshToken(userId: UserId, tokenHash: String, expiresAt: Instant): EntityJWTToken =
        jwtTokenDataSource.save(
            EntityJWTToken(
                userId = userId,
                tokenHash = tokenHash,
                expiresAt = expiresAt,
            )
        )

    @Transactional(readOnly = true)
    fun findRefreshTokenByHash(tokenHash: String): EntityJWTToken? =
        jwtTokenDataSource.findByTokenHash(tokenHash)

    @Transactional
    fun revokeRefreshToken(
        token: EntityJWTToken,
        now: Instant = Instant.now(),
    ) {
        token.revokedAt = now
        jwtTokenDataSource.save(token)
    }

    @Transactional
    fun revokeAllRefreshTokens(
        userId: UserId,
        now: Instant = Instant.now(),
    ): Int = jwtTokenDataSource.revokeAllActiveByUserId(userId, now)

    private fun getUserType(userType: UserType): EntityUserType = userTypeDataSource.findByTypeIgnoreCase(userType.name)
        ?: throw KyokuException(ErrorCode.INTERNAL_ERROR, "UserType '${userType.name}' is not configured.")

    private fun getCountry(code: String): EntityCountry = countryDataSource.findByCodeIgnoreCase(code)
        ?: throw KyokuException(ErrorCode.VALIDATION_FAILED, "Unsupported country code '$code'.")

    private fun EntityUser.toDto(): DtoUser = DtoUser(
        id = this.id,
        userType = UserType.valueOf(this.userType.type.uppercase()),
        email = this.email,
        username = this.username,
        displayName = this.displayName,
        passwordHash = this.passwordHash,
        profileUrl = this.profilePicUrl,
        birthDate = this.birthDate,
        countryCode = this.country.code,
    )
}
