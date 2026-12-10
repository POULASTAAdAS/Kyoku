package com.poulastaa.kyoku.gateway.config

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@Validated
@ConfigurationProperties(prefix = "gateway")
data class GatewayProperties(
    @field:Valid val jwt: JwtProperties,
) {
    data class JwtProperties(
        @field:NotBlank val issuer: String,
        @field:NotBlank val audience: String,
    )
}
