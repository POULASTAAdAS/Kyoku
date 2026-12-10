package com.poulastaa.kyoku.library.controller

import com.poulastaa.common.response.ErrorCode
import com.poulastaa.common.response.KyokuException
import com.poulastaa.kyoku.library.model.Endpoints
import com.poulastaa.kyoku.library.model.request.CreatePlaylistRequest
import com.poulastaa.kyoku.library.model.request.ImportPlaylistRequest
import com.poulastaa.kyoku.library.model.request.UpdatePlaylistRequest
import com.poulastaa.kyoku.library.model.response.ResponseFullPlaylist
import com.poulastaa.kyoku.library.model.response.ResponsePlaylist
import com.poulastaa.kyoku.library.service.PlaylistService
import com.poulastaa.kyoku.library.utils.PlaylistId
import com.poulastaa.kyoku.library.utils.UserId
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class PlaylistController(
    private val service: PlaylistService,
) {
    @PostMapping(Endpoints.PLAYLIST_IMPORT)
    fun importPlaylist(
        @RequestHeader("X-User-Id") rawUserId: String,
        @Valid @RequestBody req: ImportPlaylistRequest,
    ): ResponseFullPlaylist = service.importPlaylist(validateUserId(rawUserId), req)

    @GetMapping(Endpoints.PLAYLISTS)
    fun getUserPlaylists(
        @RequestHeader("X-User-Id") rawUserId: String,
    ): List<ResponsePlaylist> = service.getUserPlaylists(validateUserId(rawUserId))

    @GetMapping(Endpoints.PLAYLIST_BY_ID)
    fun getPlaylist(
        @RequestHeader("X-User-Id") rawUserId: String,
        @PathVariable id: PlaylistId,
    ): ResponseFullPlaylist = service.getPlaylist(validateUserId(rawUserId), id)

    @PostMapping(Endpoints.PLAYLISTS)
    @ResponseStatus(HttpStatus.CREATED)
    fun createPlaylist(
        @RequestHeader("X-User-Id") rawUserId: String,
        @Valid @RequestBody req: CreatePlaylistRequest,
    ): ResponsePlaylist = service.createPlaylist(validateUserId(rawUserId), req)

    @PatchMapping(Endpoints.PLAYLIST_BY_ID)
    fun updatePlaylist(
        @RequestHeader("X-User-Id") rawUserId: String,
        @PathVariable id: PlaylistId,
        @Valid @RequestBody req: UpdatePlaylistRequest,
    ): ResponsePlaylist = service.updatePlaylist(validateUserId(rawUserId), id, req)

    @DeleteMapping(Endpoints.PLAYLIST_BY_ID)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deletePlaylist(
        @RequestHeader("X-User-Id") rawUserId: String,
        @PathVariable id: PlaylistId,
    ) {
        service.deletePlaylist(validateUserId(rawUserId), id)
    }

    // TODO [Step 5 - File removal]: Add POST /api/v1/library/playlists/{id}/cover/upload-url (verify X-User-Id owns playlist, return MinIO presigned PUT URL).

    private fun validateUserId(raw: String): UserId = try {
        UUID.fromString(raw).toString()
    } catch (_: IllegalArgumentException) {
        throw KyokuException(ErrorCode.UNAUTHORIZED, "Invalid user identity header.")
    }
}
