package com.poulastaa.kyoku.library.model

import com.poulastaa.kyoku.library.utils.PlaylistId
import com.poulastaa.kyoku.library.utils.UserId

object CacheKeys {
    private const val PREFIX = "lib:"

    fun userPlaylists(userId: UserId): String = "${PREFIX}playlists:$userId"
    fun playlist(playlistId: PlaylistId): String = "${PREFIX}playlist:$playlistId"
}
