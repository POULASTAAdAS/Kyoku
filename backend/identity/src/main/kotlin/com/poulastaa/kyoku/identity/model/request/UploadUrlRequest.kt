package com.poulastaa.kyoku.identity.model.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive

data class UploadUrlRequest(
    @field:NotBlank
    val contentType: String,

    @field:Positive
    val contentLength: Long,
)
