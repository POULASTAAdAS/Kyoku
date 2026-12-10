package com.poulastaa.kyoku.library.model.response

import com.poulastaa.kyoku.library.utils.SongId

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
