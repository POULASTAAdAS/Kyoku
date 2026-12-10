package com.poulastaa.kyoku.catalog.service

import com.poulastaa.common.response.ErrorCode
import com.poulastaa.common.response.KyokuException
import com.poulastaa.common.response.PageResponse
import com.poulastaa.kyoku.catalog.database.repository.ArtistDataSource
import com.poulastaa.kyoku.catalog.database.repository.GenreDataSource
import com.poulastaa.kyoku.catalog.database.repository.SongDataSource
import com.poulastaa.kyoku.catalog.model.response.ResponseArtist
import com.poulastaa.kyoku.catalog.model.response.ResponseGenre
import com.poulastaa.kyoku.catalog.model.response.ResponseSong
import com.poulastaa.kyoku.catalog.utils.ArtistId
import com.poulastaa.kyoku.catalog.utils.SongId
import com.poulastaa.kyoku.catalog.utils.toResponseArtist
import com.poulastaa.kyoku.catalog.utils.toResponseGenre
import com.poulastaa.kyoku.catalog.utils.toResponseSong
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CatalogService(
    private val genreDataSource: GenreDataSource,
    private val artistDataSource: ArtistDataSource,
    private val songDataSource: SongDataSource,
    private val cacheService: CacheService,
) {
    @Transactional(readOnly = true)
    fun getGenres(page: Int, size: Int): PageResponse<ResponseGenre> {
        val safePage = page.coerceAtLeast(0)
        val safeSize = size.coerceIn(1, 100)

        val cached = cacheService.getGenresPage(safePage, safeSize)
        if (cached != null) return PageResponse(
            items = cached,
            nextCursor = if (cached.size == safeSize) (safePage + 1).toString() else null,
            hasMore = cached.size == safeSize,
        )


        val result = genreDataSource.findAllByOrderByPopularityDesc(PageRequest.of(safePage, safeSize))
        val items = result.content.map { it.toResponseGenre() }
        cacheService.cacheGenresPage(safePage, safeSize, items)

        return PageResponse(
            items = items,
            nextCursor = if (result.hasNext()) (safePage + 1).toString() else null,
            hasMore = result.hasNext(),
        )
    }

    @Transactional(readOnly = true)
    fun getArtists(page: Int, size: Int): PageResponse<ResponseArtist> {
        val safePage = page.coerceAtLeast(0)
        val safeSize = size.coerceIn(1, 100)
        val result = artistDataSource.findAllByOrderByFollowersDesc(PageRequest.of(safePage, safeSize))

        return PageResponse(
            items = result.content.map { it.toResponseArtist() },
            nextCursor = if (result.hasNext()) (safePage + 1).toString() else null,
            hasMore = result.hasNext(),
        )
    }

    @Transactional(readOnly = true)
    fun getArtistById(
        artistId: ArtistId,
    ): ResponseArtist = artistDataSource.findById(artistId).orElseThrow {
        KyokuException(ErrorCode.NOT_FOUND, "Artist $artistId not found.")
    }.toResponseArtist()

    @Transactional(readOnly = true)
    fun getSongById(
        songId: SongId,
    ): ResponseSong = songDataSource.findAllByIdIn(listOf(songId)).firstOrNull()?.toResponseSong()
        ?: throw KyokuException(ErrorCode.NOT_FOUND, "Song $songId not found.")
}
