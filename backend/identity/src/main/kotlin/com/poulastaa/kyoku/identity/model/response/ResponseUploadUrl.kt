package com.poulastaa.kyoku.identity.model.response

data class ResponseUploadUrl(
    val uploadUrl: String,
    val publicUrl: String,
    val expiresInSeconds: Int,
)
