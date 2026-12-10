package com.poulastaa.kyoku.library.model.response

import com.poulastaa.kyoku.library.utils.PlaylistId
import java.time.Instant

data class ResponsePlaylist(
    val id: PlaylistId,
    val name: String,
    val description: String? = null,
    val coverImage: String? = null,
    val isPublic: Boolean,
    val spotifyPlaylistId: String? = null,
    val trackCount: Int,
    val createdAt: Instant? = null,
    val updatedAt: Instant? = null,
)
