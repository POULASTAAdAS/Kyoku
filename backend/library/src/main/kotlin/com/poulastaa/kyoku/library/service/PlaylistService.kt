package com.poulastaa.kyoku.library.service

import com.poulastaa.common.response.ErrorCode
import com.poulastaa.common.response.KyokuException
import com.poulastaa.kyoku.library.database.document.DocumentPlaylist
import com.poulastaa.kyoku.library.database.repository.PlaylistDataSource
import com.poulastaa.kyoku.library.model.request.CreatePlaylistRequest
import com.poulastaa.kyoku.library.model.request.ImportPlaylistRequest
import com.poulastaa.kyoku.library.model.request.UpdatePlaylistRequest
import com.poulastaa.kyoku.library.model.response.ResponseFullPlaylist
import com.poulastaa.kyoku.library.model.response.ResponsePlaylist
import com.poulastaa.kyoku.library.utils.PlaylistId
import com.poulastaa.kyoku.library.utils.UserId
import com.poulastaa.kyoku.library.utils.toResponsePlaylist
import org.springframework.stereotype.Service

@Service
class PlaylistService(
    private val playlistDataSource: PlaylistDataSource,
    private val spotifyClient: SpotifyClient,
    private val catalogClient: CatalogClient,
    private val cacheService: CacheService,
) {
    fun importPlaylist(userId: UserId, request: ImportPlaylistRequest): ResponseFullPlaylist {
        val existing = playlistDataSource.findByUserIdAndSpotifyPlaylistId(userId, request.spotifyPlaylistId)
        if (existing != null && !request.force) {
            val songs = catalogClient.getSongsByIds(userId, existing.songIds)
            return ResponseFullPlaylist(
                playlist = existing.toResponsePlaylist(),
                songs = songs,
            )
        }

        val spotifyPlaylist = spotifyClient.getPlaylist(request.spotifyPlaylistId)
        val matchedSongIds = catalogClient.matchSongs(userId, spotifyPlaylist.tracks)

        val toSave = if (existing != null) {
            existing.copy(
                name = spotifyPlaylist.name ?: existing.name,
                songIds = matchedSongIds,
            )
        } else {
            DocumentPlaylist(
                userId = userId,
                name = spotifyPlaylist.name ?: "Imported Playlist",
                isPublic = false,
                songIds = matchedSongIds,
                spotifyPlaylistId = request.spotifyPlaylistId,
            )
        }

        val saved = playlistDataSource.save(toSave)
        cacheService.evictUserPlaylists(userId)

        val songs = catalogClient.getSongsByIds(userId, saved.songIds)
        return ResponseFullPlaylist(
            playlist = saved.toResponsePlaylist(),
            songs = songs,
        )
    }

    fun getUserPlaylists(userId: UserId): List<ResponsePlaylist> {
        val cached = cacheService.getUserPlaylists(userId)
        if (cached != null) return cached

        val playlists = playlistDataSource.findAllByUserIdOrderByUpdatedAtDesc(userId)
            .map { it.toResponsePlaylist() }
        cacheService.cacheUserPlaylists(userId, playlists)
        return playlists
    }

    fun getPlaylist(userId: UserId, playlistId: PlaylistId): ResponseFullPlaylist {
        val doc = playlistDataSource.findByIdAndUserId(playlistId, userId)
            ?: throw KyokuException(ErrorCode.NOT_FOUND, "Playlist not found.")

        val songs = catalogClient.getSongsByIds(userId, doc.songIds)
        return ResponseFullPlaylist(
            playlist = doc.toResponsePlaylist(),
            songs = songs,
        )
    }

    fun createPlaylist(userId: UserId, request: CreatePlaylistRequest): ResponsePlaylist {
        val saved = playlistDataSource.save(
            DocumentPlaylist(
                userId = userId,
                name = request.name.trim(),
                description = request.description?.trim(),
                isPublic = request.isPublic,
                songIds = request.songIds.distinct(),
            )
        )
        cacheService.evictUserPlaylists(userId)
        return saved.toResponsePlaylist()
    }

    fun updatePlaylist(userId: UserId, playlistId: PlaylistId, request: UpdatePlaylistRequest): ResponsePlaylist {
        val existing = playlistDataSource.findByIdAndUserId(playlistId, userId)
            ?: throw KyokuException(ErrorCode.NOT_FOUND, "Playlist not found.")

        val updated = existing.copy(
            name = request.name?.trim() ?: existing.name,
            description = request.description?.trim() ?: existing.description,
            isPublic = request.isPublic ?: existing.isPublic,
            songIds = request.songIds?.distinct() ?: existing.songIds,
        )

        val saved = playlistDataSource.save(updated)
        cacheService.evictUserPlaylists(userId)
        cacheService.evictPlaylist(playlistId)
        return saved.toResponsePlaylist()
    }

    fun deletePlaylist(userId: UserId, playlistId: PlaylistId) {
        val deleted = playlistDataSource.deleteByIdAndUserId(playlistId, userId)
        if (deleted == 0L) {
            throw KyokuException(ErrorCode.NOT_FOUND, "Playlist not found.")
        }
        cacheService.evictUserPlaylists(userId)
        cacheService.evictPlaylist(playlistId)
    }

    // TODO [Step 5 - File removal]: Add POST /api/v1/library/playlists/{id}/cover/upload-url (verify X-User-Id owns playlist, return MinIO presigned PUT URL).
}
