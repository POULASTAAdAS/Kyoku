package com.poulastaa.kyoku.identity.service

import com.poulastaa.common.response.ErrorCode
import com.poulastaa.common.response.KyokuException
import com.poulastaa.kyoku.identity.utils.toResponseUser
import com.poulastaa.kyoku.identity.model.request.UpdateProfileRequest
import com.poulastaa.kyoku.identity.model.response.ResponseUser
import com.poulastaa.kyoku.identity.utils.UserId
import org.springframework.stereotype.Service

@Service
class UserService(
    private val databaseService: DatabaseService,
    private val cacheService: CacheService,
) {
    fun getProfile(userId: UserId): ResponseUser {
        val cached = cacheService.getUser(userId)
        if (cached != null) return cached.toResponseUser()

        val user = databaseService.findUserById(userId)
            ?: throw KyokuException(ErrorCode.NOT_FOUND, "User not found.")
        cacheService.cacheUser(user)
        return user.toResponseUser()
    }

    fun updateProfile(userId: UserId, request: UpdateProfileRequest): ResponseUser {
        val updated = databaseService.updateProfile(
            userId = userId,
            displayName = request.displayName,
            username = request.username,
            birthDate = request.birthDate,
            countryCode = request.countryCode,
        )
        cacheService.cacheUser(updated)
        return updated.toResponseUser()
    }

    // TODO [Step 5 - File removal]: Add POST /api/v1/identity/me/avatar/upload-url using MinioClient to return a short-lived presigned PUT URL for profile pictures.
}
