package com.poulastaa.kyoku.catalog.service

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import com.poulastaa.kyoku.catalog.config.CatalogProperties
import com.poulastaa.kyoku.catalog.model.CacheKeys
import com.poulastaa.kyoku.catalog.model.response.ResponseGenre
import com.poulastaa.kyoku.catalog.utils.SongId
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import java.time.Duration

@Service
class CacheService(
    private val redisTemplate: StringRedisTemplate,
    private val objectMapper: ObjectMapper,
    private val properties: CatalogProperties,
) {
    private val genreListType = object : TypeReference<List<ResponseGenre>>() {}

    fun getSongMasterPlaylist(
        songId: SongId,
    ): String? = redisTemplate.opsForValue().get(CacheKeys.songMasterPlaylist(songId))

    fun cacheSongMasterPlaylist(
        songId: SongId,
        masterPlaylist: String,
    ) = redisTemplate.opsForValue().set(
        CacheKeys.songMasterPlaylist(songId),
        masterPlaylist,
        Duration.ofMinutes(properties.cache.streamPathTtlMinutes),
    )

    fun getGenresPage(
        page: Int,
        size: Int,
    ): List<ResponseGenre>? {
        val raw = redisTemplate.opsForValue().get(CacheKeys.genresPage(page, size)) ?: return null
        return objectMapper.readValue(raw, genreListType)
    }

    fun cacheGenresPage(
        page: Int, size: Int,
        genres: List<ResponseGenre>,
    ) = redisTemplate.opsForValue().set(
        CacheKeys.genresPage(page, size),
        objectMapper.writeValueAsString(genres),
        Duration.ofMinutes(properties.cache.genreTtlMinutes),
    )
}
