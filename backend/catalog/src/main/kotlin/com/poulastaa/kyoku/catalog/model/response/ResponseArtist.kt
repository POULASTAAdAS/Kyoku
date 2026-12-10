package com.poulastaa.kyoku.catalog.model.response

import com.poulastaa.kyoku.catalog.utils.ArtistId
import java.time.LocalDate

data class ResponseArtist(
    val id: ArtistId,
    val name: String,
    val coverImage: String? = null,
    val followers: Long,
    val biography: String? = null,
    val birthDate: LocalDate? = null,
    val monthlyListeners: Long = 0,
)
