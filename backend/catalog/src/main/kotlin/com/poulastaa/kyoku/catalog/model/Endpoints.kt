package com.poulastaa.kyoku.catalog.model

object Endpoints {
    private const val API = "/api"
    private const val VERSION = "v1"
    private const val SERVICE = "catalog"
    private const val BASE = "$API/$VERSION/$SERVICE"

    const val GENRES = "$BASE/genres"
    const val ARTISTS = "$BASE/artists"
    const val ARTIST_BY_ID = "$ARTISTS/{id}"
    const val ARTIST_IMPORT = "$ARTISTS/import"
    const val SONGS = "$BASE/songs"
    const val SONG_BY_ID = "$SONGS/{id}"
    const val SONG_STREAM_URL = "$SONGS/{id}/stream-url"
    const val SEARCH_SONGS = "$BASE/search/songs"
    const val SEARCH_ARTISTS = "$BASE/search/artists"
}
