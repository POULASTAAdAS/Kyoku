package com.poulastaa.kyoku.identity.config

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@Validated
@ConfigurationProperties(prefix = "identity")
data class IdentityProperties(
    @field:Valid val jwt: JwtProperties,
    @field:Valid val google: GoogleProperties,
    @field:Valid val bcrypt: BcryptProperties,
    @field:Valid val otp: OtpProperties,
    @field:Valid val verifyEmail: VerifyEmailProperties,
    @field:Valid val minio: MinioProperties,
) {
    data class JwtProperties(
        @field:NotBlank val issuer: String,
        @field:NotBlank val audience: String,
        @field:NotBlank val keyId: String,
        val privateKeyPem: String = "",
        @field:Positive val accessTokenTtlMinutes: Long,
        @field:Positive val refreshTokenTtlDays: Long,
    )

    data class GoogleProperties(
        val clientId: String,
    )

    data class BcryptProperties(
        @field:Positive val strength: Int,
    )

    data class OtpProperties(
        @field:Positive val ttlMinutes: Long,
        @field:Positive val maxAttempts: Int,
    )

    data class VerifyEmailProperties(
        @field:Positive val ttlMinutes: Long,
        @field:NotBlank val baseUrl: String,
    )

    data class MinioProperties(
        @field:NotBlank val endpoint: String,
        @field:NotBlank val accessKey: String,
        @field:NotBlank val secretKey: String,
        @field:NotBlank val bucket: String,
        @field:NotBlank val publicBaseUrl: String,
        @field:Positive val presignTtlSeconds: Int,
        @field:Positive val maxAvatarBytes: Long,
    )
}
