package com.poulastaa.setup.network.model

import com.poulastaa.common.domain.model.DtoPlaylist
import com.poulastaa.common.domain.model.DtoPlaylistVisibility
import kotlinx.serialization.Serializable

@Serializable
data class PlaylistResponse(
    val id: String,
    val name: String,
    val description: String? = null,
    val coverImage: String? = null,
    val isPublic: Boolean = true,
    val spotifyPlaylistId: String? = null,
    val trackCount: Int = 0,
    val createdAt: String? = null,
    val updatedAt: String? = null,
) {
    fun toDto() = DtoPlaylist(
        id = id,
        name = name,
        popularity = trackCount.toLong(),
        visibility = if (isPublic) DtoPlaylistVisibility.PUBLIC else DtoPlaylistVisibility.PRIVATE,
        spotifyPlaylistId = spotifyPlaylistId,
    )
}
