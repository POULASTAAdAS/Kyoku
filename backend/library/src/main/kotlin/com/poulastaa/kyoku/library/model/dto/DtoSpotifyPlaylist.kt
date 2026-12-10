package com.poulastaa.kyoku.library.model.dto

data class DtoSpotifyPlaylist(
    val name: String?,
    val tracks: List<DtoSpotifyTrack>,
)

data class DtoSpotifyTrack(
    val position: Int,
    val title: String,
    val artists: List<String>,
    val album: String? = null,
)
