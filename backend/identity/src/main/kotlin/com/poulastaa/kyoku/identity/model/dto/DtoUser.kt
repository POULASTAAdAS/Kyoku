package com.poulastaa.kyoku.identity.model.dto

import com.poulastaa.kyoku.identity.utils.UserId
import java.time.LocalDate

data class DtoUser(
    val id: UserId,
    val userType: UserType,
    val email: String,
    val username: String,
    val displayName: String,
    val passwordHash: String,
    val profileUrl: String? = null,
    val birthDate: LocalDate? = null,
    val countryCode: String,
) {
    override fun toString(): String =
        """
        DtoUser(
            id=$id,
            userType=$userType,
            email=$email,
            username=$username,
            displayName=$displayName,
            passwordHash=[REDACTED],
            profileUrl=$profileUrl,
            birthDate=$birthDate,
            countryCode=$countryCode
        )
        """.trimIndent()
}
