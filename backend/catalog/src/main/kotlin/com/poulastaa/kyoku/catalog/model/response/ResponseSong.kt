package com.poulastaa.kyoku.catalog.model.response

import com.poulastaa.kyoku.catalog.utils.AlbumId
import com.poulastaa.kyoku.catalog.utils.ArtistId
import com.poulastaa.kyoku.catalog.utils.SongId

data class ResponseArtistSummary(
    val id: ArtistId,
    val name: String,
    val coverImage: String? = null,
)

data class ResponseAlbumSummary(
    val id: AlbumId,
    val name: String,
)

data class ResponseSong(
    val id: SongId,
    val title: String,
    val poster: String? = null,
    val releaseYear: Int,
    val composer: String? = null,
    val popularity: Long,
    val artists: List<ResponseArtistSummary> = emptyList(),
    val album: ResponseAlbumSummary? = null,
)
