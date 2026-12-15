package com.poulastaa.kyoku.identity.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.poulastaa.kyoku.identity.model.CacheKeys
import com.poulastaa.kyoku.identity.model.dto.DtoUser
import com.poulastaa.kyoku.identity.model.dto.PendingSignup
import com.poulastaa.kyoku.identity.utils.UserId
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import java.time.Duration

@Service
class CacheService(
    private val redisTemplate: StringRedisTemplate,
    private val objectMapper: ObjectMapper,
) {
    private val userCacheTtl = Duration.ofMinutes(30)

    fun getUser(userId: UserId): DtoUser? {
        val raw = redisTemplate.opsForValue().get(CacheKeys.userProfile(userId)) ?: return null
        return objectMapper.readValue(raw, DtoUser::class.java)
    }

    fun cacheUser(user: DtoUser) = redisTemplate.opsForValue().set(
        CacheKeys.userProfile(user.id),
        objectMapper.writeValueAsString(user),
        userCacheTtl,
    )

    fun evictUser(userId: UserId) = redisTemplate.delete(CacheKeys.userProfile(userId))


    fun savePendingSignup(pending: PendingSignup, verifyTokenHash: String, ttlMinutes: Long) {
        val ttl = Duration.ofMinutes(ttlMinutes)
        redisTemplate.opsForValue().set(
            CacheKeys.pendingSignup(pending.registrationId),
            objectMapper.writeValueAsString(pending),
            ttl,
        )
        redisTemplate.opsForValue().set(
            CacheKeys.verifyEmailToken(verifyTokenHash),
            pending.registrationId,
            ttl,
        )
    }

    fun consumeVerifyEmailToken(verifyTokenHash: String): String? =
        redisTemplate.opsForValue().getAndDelete(CacheKeys.verifyEmailToken(verifyTokenHash))

    fun markVerifyEmailTokenUsed(verifyTokenHash: String, ttlMinutes: Long) {
        redisTemplate.opsForValue().set(
            CacheKeys.verifyEmailUsedToken(verifyTokenHash),
            "1",
            Duration.ofMinutes(ttlMinutes),
        )
    }

    fun isVerifyEmailTokenUsed(verifyTokenHash: String): Boolean =
        redisTemplate.hasKey(CacheKeys.verifyEmailUsedToken(verifyTokenHash))

    fun consumePendingSignup(registrationId: String): PendingSignup? {
        val raw = redisTemplate.opsForValue().getAndDelete(CacheKeys.pendingSignup(registrationId)) ?: return null
        return objectMapper.readValue(raw, PendingSignup::class.java)
    }

    fun getPendingSignup(registrationId: String): PendingSignup? {
        val raw = redisTemplate.opsForValue().get(CacheKeys.pendingSignup(registrationId)) ?: return null
        return objectMapper.readValue(raw, PendingSignup::class.java)
    }

    fun updatePendingSignup(
        pending: PendingSignup,
        ttlMinutes: Long,
    ) = redisTemplate.opsForValue().set(
        CacheKeys.pendingSignup(pending.registrationId),
        objectMapper.writeValueAsString(pending),
        Duration.ofMinutes(ttlMinutes),
    )

    fun saveForgotPasswordOtp(email: String, otpHash: String, ttlMinutes: Long) {
        val ttl = Duration.ofMinutes(ttlMinutes)

        redisTemplate.opsForValue().set(CacheKeys.forgotPasswordOtp(email), otpHash, ttl)
        redisTemplate.opsForValue().set(CacheKeys.forgotPasswordAttempts(email), "0", ttl)
    }

    fun getForgotPasswordOtpHash(email: String): String? =
        redisTemplate.opsForValue().get(CacheKeys.forgotPasswordOtp(email))

    fun incrementOtpAttempts(email: String): Long =
        redisTemplate.opsForValue().increment(CacheKeys.forgotPasswordAttempts(email)) ?: 1L

    fun clearForgotPasswordOtp(email: String) {
        redisTemplate.delete(CacheKeys.forgotPasswordOtp(email))
        redisTemplate.delete(CacheKeys.forgotPasswordAttempts(email))
    }

    fun savePasswordResetToken(
        tokenHash: String,
        userId: UserId,
        ttlMinutes: Long,
    ) = redisTemplate.opsForValue().set(
        CacheKeys.passwordResetToken(tokenHash),
        userId.toString(),
        Duration.ofMinutes(ttlMinutes),
    )

    fun consumePasswordResetToken(tokenHash: String): UserId? {
        val raw = redisTemplate.opsForValue().getAndDelete(CacheKeys.passwordResetToken(tokenHash)) ?: return null
        return UserId.fromString(raw)
    }
}
