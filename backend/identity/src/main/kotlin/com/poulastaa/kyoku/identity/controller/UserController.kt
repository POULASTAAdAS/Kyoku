package com.poulastaa.kyoku.identity.controller

import com.poulastaa.common.response.ErrorCode
import com.poulastaa.common.response.KyokuException
import com.poulastaa.kyoku.identity.model.Endpoints
import com.poulastaa.kyoku.identity.model.request.UpdateProfileRequest
import com.poulastaa.kyoku.identity.model.request.UploadUrlRequest
import com.poulastaa.kyoku.identity.model.response.ResponseUploadUrl
import com.poulastaa.kyoku.identity.model.response.ResponseUser
import com.poulastaa.kyoku.identity.service.UserService
import com.poulastaa.kyoku.identity.utils.UserId
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class UserController(
    private val service: UserService,
) {
    @GetMapping(Endpoints.USER_ME)
    fun getMe(
        @RequestHeader("X-User-Id") rawUserId: String,
    ): ResponseUser = service.getProfile(parseUserId(rawUserId))

    @PatchMapping(Endpoints.USER_PROFILE)
    fun updateProfile(
        @RequestHeader("X-User-Id") rawUserId: String,
        @Valid @RequestBody req: UpdateProfileRequest,
    ): ResponseUser = service.updateProfile(parseUserId(rawUserId), req)

    @PostMapping(Endpoints.USER_AVATAR_UPLOAD_URL)
    fun createAvatarUploadUrl(
        @RequestHeader("X-User-Id") rawUserId: String,
        @Valid @RequestBody req: UploadUrlRequest,
    ): ResponseUploadUrl = service.createAvatarUploadUrl(
        userId = parseUserId(rawUserId),
        request = req
    )

    private fun parseUserId(raw: String): UserId = try {
        UUID.fromString(raw)
    } catch (_: IllegalArgumentException) {
        throw KyokuException(ErrorCode.UNAUTHORIZED, "Invalid user identity header.")
    }
}
