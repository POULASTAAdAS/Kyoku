package com.poulastaa.kyoku.library.model.response

data class ResponseFullPlaylist(
    val playlist: ResponsePlaylist,
    val songs: List<ResponseSong>,
)
