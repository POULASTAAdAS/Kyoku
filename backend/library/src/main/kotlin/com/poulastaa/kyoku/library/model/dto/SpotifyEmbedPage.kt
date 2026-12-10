package com.poulastaa.kyoku.library.model.dto

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

/**
 * `__NEXT_DATA__` JSON of the public Spotify embed page (`open.spotify.com/embed/playlist/{id}`).
 * Path: `props.pageProps.state.data.entity`.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class SpotifyEmbedPage(
    val props: Props? = null,
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Props(
        val pageProps: PageProps? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class PageProps(
        val state: State? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class State(
        val data: Data? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Data(
        val entity: SpotifyEmbedEntity? = null,
    )
}

@JsonIgnoreProperties(ignoreUnknown = true)
data class SpotifyEmbedEntity(
    val name: String? = null,
    val trackList: List<SpotifyEmbedTrack>? = null,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class SpotifyEmbedTrack(
    val title: String? = null,
    val subtitle: String? = null,
)
