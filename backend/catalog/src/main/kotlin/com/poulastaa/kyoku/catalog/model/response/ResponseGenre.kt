package com.poulastaa.kyoku.catalog.model.response

import com.poulastaa.kyoku.catalog.utils.GenreId

data class ResponseGenre(
    val id: GenreId,
    val name: String,
    val coverImage: String? = null,
    val popularity: Long,
)
