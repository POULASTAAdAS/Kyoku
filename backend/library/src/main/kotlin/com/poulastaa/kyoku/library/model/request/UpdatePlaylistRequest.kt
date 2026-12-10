package com.poulastaa.kyoku.library.model.request

import com.poulastaa.kyoku.library.utils.SongId
import jakarta.validation.constraints.Size

data class UpdatePlaylistRequest(
    @field:Size(min = 1, max = 120)
    val name: String? = null,

    @field:Size(max = 500)
    val description: String? = null,

    val isPublic: Boolean? = null,

    val songIds: List<SongId>? = null,
)
