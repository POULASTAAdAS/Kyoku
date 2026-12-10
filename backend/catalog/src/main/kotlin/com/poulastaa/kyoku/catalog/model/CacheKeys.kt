package com.poulastaa.kyoku.catalog.model

import com.poulastaa.kyoku.catalog.utils.SongId

object CacheKeys {
    private const val PREFIX = "cat:"

    fun songMasterPlaylist(songId: SongId): String = "${PREFIX}song:stream:$songId"
    fun genresPage(page: Int, size: Int): String = "${PREFIX}genres:$page:$size"
}
