package com.poulastaa.common.domain.model

data class DtoPlaylist(
    val id: String,
    val name: String,
    val popularity: Long = 0,
    val visibility: DtoPlaylistVisibility = DtoPlaylistVisibility.PUBLIC,
    val spotifyPlaylistId: String? = null,
)

enum class DtoPlaylistVisibility {
    PUBLIC,
    PRIVATE,
}
