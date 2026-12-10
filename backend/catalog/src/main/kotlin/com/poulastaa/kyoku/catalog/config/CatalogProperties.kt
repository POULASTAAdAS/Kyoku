package com.poulastaa.kyoku.catalog.config

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@Validated
@ConfigurationProperties(prefix = "catalog")
data class CatalogProperties(
    @field:Valid val media: MediaProperties,
    @field:Valid val cache: CacheProperties,
) {
    data class MediaProperties(
        @field:NotBlank val baseUrl: String,
        @field:NotBlank val tokenSecret: String,
        @field:Positive val tokenTtlSeconds: Long,
    )

    data class CacheProperties(
        @field:Positive val streamPathTtlMinutes: Long,
        @field:Positive val genreTtlMinutes: Long,
    )
}
