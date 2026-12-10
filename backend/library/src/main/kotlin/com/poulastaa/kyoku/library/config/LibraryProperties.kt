package com.poulastaa.kyoku.library.config

import jakarta.validation.Valid
import jakarta.validation.constraints.Positive
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@Validated
@ConfigurationProperties(prefix = "library")
data class LibraryProperties(
    @field:Valid val catalog: CatalogProperties,
    @field:Valid val cache: CacheProperties,
) {
    data class CatalogProperties(
        val grpcEnabled: Boolean,
    )

    data class CacheProperties(
        @field:Positive val playlistTtlMinutes: Long,
    )
}
