package com.poulastaa.kyoku.identity.utils

import com.poulastaa.kyoku.identity.model.dto.DtoUser
import com.poulastaa.kyoku.identity.model.response.ResponseUser

fun DtoUser.toResponseUser(): ResponseUser = ResponseUser(
    id = id.toString(),
    email = email,
    username = username,
    displayName = displayName,
    profileUrl = profileUrl,
    birthDate = birthDate,
    countryCode = countryCode,
)
