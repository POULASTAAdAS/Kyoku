package com.poulastaa.kyoku.library.model

object Endpoints {
    private const val API = "/api"
    private const val VERSION = "v1"
    private const val SERVICE = "library"
    private const val BASE = "$API/$VERSION/$SERVICE"

    const val PLAYLISTS = "$BASE/playlists"
    const val PLAYLIST_BY_ID = "$PLAYLISTS/{id}"
    const val PLAYLIST_IMPORT = "$PLAYLISTS/import"
}
