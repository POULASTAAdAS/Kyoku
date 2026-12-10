package com.poulastaa.kyoku.catalog.controller

import com.poulastaa.common.response.ErrorCode
import com.poulastaa.common.response.KyokuException
import com.poulastaa.common.response.PageResponse
import com.poulastaa.kyoku.catalog.model.Endpoints
import com.poulastaa.kyoku.catalog.model.response.ResponseArtist
import com.poulastaa.kyoku.catalog.model.response.ResponseGenre
import com.poulastaa.kyoku.catalog.model.response.ResponseSong
import com.poulastaa.kyoku.catalog.model.response.ResponseStreamUrl
import com.poulastaa.kyoku.catalog.service.CatalogService
import com.poulastaa.kyoku.catalog.service.SearchService
import com.poulastaa.kyoku.catalog.service.SongStreamService
import com.poulastaa.kyoku.catalog.utils.ArtistId
import com.poulastaa.kyoku.catalog.utils.SongId
import com.poulastaa.kyoku.catalog.utils.UserId
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class CatalogController(
    private val catalogService: CatalogService,
    private val searchService: SearchService,
    private val songStreamService: SongStreamService,
) {
    @GetMapping(Endpoints.GENRES)
    fun getGenres(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<ResponseGenre> = catalogService.getGenres(page, size)

    @GetMapping(Endpoints.ARTISTS)
    fun getArtists(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<ResponseArtist> = catalogService.getArtists(page, size)

    @GetMapping(Endpoints.ARTIST_BY_ID)
    fun getArtistById(@PathVariable id: ArtistId): ResponseArtist =
        catalogService.getArtistById(id)

    @GetMapping(Endpoints.ARTIST_IMPORT)
    fun importArtists(
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) countryCode: String?,
        @RequestParam(required = false, defaultValue = "") exclude: List<String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<ResponseArtist> = searchService.searchArtists(q, countryCode, exclude, page, size)

    @GetMapping(Endpoints.SONG_BY_ID)
    fun getSongById(@PathVariable id: SongId): ResponseSong =
        catalogService.getSongById(id)

    @GetMapping(Endpoints.SONG_STREAM_URL)
    fun getSongStreamUrl(
        @PathVariable id: SongId,
        @RequestHeader("X-User-Id") rawUserId: String,
    ): ResponseStreamUrl = songStreamService.getStreamUrl(id, validateUserId(rawUserId))

    @GetMapping(Endpoints.SEARCH_SONGS)
    fun searchSongs(
        @RequestParam q: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<ResponseSong> = searchService.searchSongs(q, page, size)

    @GetMapping(Endpoints.SEARCH_ARTISTS)
    fun searchArtists(
        @RequestParam q: String,
        @RequestParam(required = false) countryCode: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<ResponseArtist> = searchService.searchArtists(q, countryCode, emptyList(), page, size)

    private fun validateUserId(raw: String): UserId = try {
        UUID.fromString(raw).toString()
    } catch (_: IllegalArgumentException) {
        throw KyokuException(ErrorCode.UNAUTHORIZED, "Invalid user identity header.")
    }
}
