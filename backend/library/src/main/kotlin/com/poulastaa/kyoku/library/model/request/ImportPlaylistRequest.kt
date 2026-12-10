package com.poulastaa.kyoku.library.model.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

data class ImportPlaylistRequest(
    @field:NotBlank
    @field:Pattern(
        regexp = "^[A-Za-z0-9]{15,30}$",
        message = "spotifyPlaylistId must be 15-30 alphanumeric characters",
    )
    val spotifyPlaylistId: String,

    val force: Boolean = false,
)
