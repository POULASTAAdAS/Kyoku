package com.poulastaa.kyoku.library.model.response

import com.poulastaa.kyoku.library.utils.ArtistId

data class ResponseArtistSummary(
    val id: ArtistId,
    val name: String,
    val coverImage: String? = null,
)
