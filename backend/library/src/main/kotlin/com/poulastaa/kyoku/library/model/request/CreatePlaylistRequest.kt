package com.poulastaa.kyoku.library.model.request

import com.poulastaa.kyoku.library.utils.SongId
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class CreatePlaylistRequest(
    @field:NotBlank
    @field:Size(min = 1, max = 120)
    val name: String,

    @field:Size(max = 500)
    val description: String? = null,

    val isPublic: Boolean = false,

    val songIds: List<SongId> = emptyList(),
)
