package com.poulastaa.kyoku.identity.service

import com.poulastaa.common.response.ErrorCode
import com.poulastaa.common.response.KyokuException
import com.poulastaa.kyoku.identity.config.IdentityProperties
import com.poulastaa.kyoku.identity.model.request.UpdateProfileRequest
import com.poulastaa.kyoku.identity.model.request.UploadUrlRequest
import com.poulastaa.kyoku.identity.model.response.ResponseUploadUrl
import com.poulastaa.kyoku.identity.model.response.ResponseUser
import com.poulastaa.kyoku.identity.utils.UserId
import com.poulastaa.kyoku.identity.utils.toResponseUser
import io.minio.GetPresignedObjectUrlArgs
import io.minio.MinioClient
import io.minio.http.Method
import org.springframework.stereotype.Service
import java.util.concurrent.TimeUnit

@Service
class UserService(
    private val databaseService: DatabaseService,
    private val cacheService: CacheService,
    private val minioClient: MinioClient,
    private val properties: IdentityProperties,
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
            username = request.username,
            birthDate = request.birthDate,
            countryCode = request.countryCode,
        )
        cacheService.cacheUser(updated)
        return updated.toResponseUser()
    }

    /**
     * Presigned avatar upload flow (3 steps):
     * 1. Client calls POST /api/v1/identity/me/avatar/upload-url with { contentType, contentLength }
     *    and receives { uploadUrl, publicUrl, expiresInSeconds }.
     * 2. Client sends PUT <uploadUrl> with Content-Type and raw image bytes directly to MinIO
     *    (bypasses gateway & JVM; overwrites avatars/<userId>/avatar.<ext> in place).
     * 3. After MinIO returns 200 OK, client saves publicUrl via PATCH /api/v1/identity/profile
     *    so User.profile_pic is updated only once the upload succeeds.
     */
    fun createAvatarUploadUrl(
        userId: UserId,
        request: UploadUrlRequest,
    ): ResponseUploadUrl {
        val ext = ALLOWED_IMAGE_TYPES[request.contentType.lowercase()]
            ?: throw KyokuException(
                errorCode = ErrorCode.VALIDATION_FAILED,
                message = "Unsupported image type '${request.contentType}'. Allowed: image/jpeg, image/png, image/webp.",
                fieldErrors = mapOf("contentType" to "Unsupported image type '${request.contentType}'. Allowed: image/jpeg, image/png, image/webp."),
            )

        if (request.contentLength > properties.minio.maxAvatarBytes) {
            throw KyokuException(
                errorCode = ErrorCode.VALIDATION_FAILED,
                message = "File exceeds maximum allowed size of ${properties.minio.maxAvatarBytes} bytes.",
                fieldErrors = mapOf("contentLength" to "File exceeds maximum allowed size of ${properties.minio.maxAvatarBytes} bytes."),
            )
        }

        val objectKey = "avatars/$userId/avatar.$ext"
        val uploadUrl = minioClient.getPresignedObjectUrl(
            GetPresignedObjectUrlArgs.builder()
                .method(Method.PUT)
                .bucket(properties.minio.bucket)
                .`object`(objectKey)
                .expiry(properties.minio.presignTtlSeconds, TimeUnit.SECONDS)
                .extraHeaders(mapOf("Content-Type" to request.contentType))
                .build()
        )

        return ResponseUploadUrl(
            uploadUrl = uploadUrl,
            publicUrl = "${properties.minio.publicBaseUrl.removeSuffix("/")}/$objectKey",
            expiresInSeconds = properties.minio.presignTtlSeconds,
        )
    }

    private companion object {
        val ALLOWED_IMAGE_TYPES = mapOf(
            "image/jpeg" to "jpg",
            "image/png" to "png",
            "image/webp" to "webp",
        )
    }
}
