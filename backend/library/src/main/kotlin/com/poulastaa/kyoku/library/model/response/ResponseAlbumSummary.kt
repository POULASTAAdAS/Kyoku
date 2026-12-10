package com.poulastaa.kyoku.library.model.response

import com.poulastaa.kyoku.library.utils.AlbumId

data class ResponseAlbumSummary(
    val id: AlbumId,
    val name: String,
)
