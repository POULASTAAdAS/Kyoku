package com.poulastaa.setup.network.model

import com.poulastaa.common.domain.model.DtoAlbum
import com.poulastaa.common.domain.model.DtoArtist
import com.poulastaa.common.domain.model.DtoSong
import com.poulastaa.common.domain.model.DtoSongInfo
import kotlinx.serialization.Serializable

@Serializable
data class SongResponse(
    val id: Long,
    val title: String,
    val poster: String? = null,
    val releaseYear: Int = 0,
    val composer: String? = null,
    val popularity: Long = 0,
    val artists: List<ArtistResponse> = emptyList(),
    val album: AlbumResponse? = null,
) {
    fun toDto() = DtoSong(
        id = id,
        title = title,
        poster = poster?.takeIf { it.isNotBlank() },
        info = DtoSongInfo(
            songId = id,
            releaseYear = releaseYear,
            popularity = popularity,
        ),
        artists = artists.map(ArtistResponse::toDto),
        albums = listOfNotNull(album?.toDto()),
    )
}

@Serializable
data class ArtistResponse(
    val id: Long,
    val name: String,
    val coverImage: String? = null,
) {
    fun toDto() = DtoArtist(
        id = id,
        name = name,
        coverImage = coverImage?.takeIf { it.isNotBlank() },
    )
}

@Serializable
data class AlbumResponse(
    val id: Long,
    val name: String,
) {
    fun toDto() = DtoAlbum(
        id = id,
        name = name,
    )
}
