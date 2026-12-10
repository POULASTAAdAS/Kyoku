package com.poulastaa.kyoku.library.service

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import com.poulastaa.kyoku.library.config.LibraryProperties
import com.poulastaa.kyoku.library.model.CacheKeys
import com.poulastaa.kyoku.library.model.response.ResponsePlaylist
import com.poulastaa.kyoku.library.utils.PlaylistId
import com.poulastaa.kyoku.library.utils.UserId
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import java.time.Duration

@Service
class CacheService(
    private val redisTemplate: StringRedisTemplate,
    private val objectMapper: ObjectMapper,
    private val properties: LibraryProperties,
) {
    private val playlistListType = object : TypeReference<List<ResponsePlaylist>>() {}

    private fun ttl(): Duration = Duration.ofMinutes(properties.cache.playlistTtlMinutes)

    fun getUserPlaylists(userId: UserId): List<ResponsePlaylist>? {
        val raw = redisTemplate.opsForValue().get(CacheKeys.userPlaylists(userId)) ?: return null
        return objectMapper.readValue(raw, playlistListType)
    }

    fun cacheUserPlaylists(userId: UserId, playlists: List<ResponsePlaylist>) {
        redisTemplate.opsForValue().set(
            CacheKeys.userPlaylists(userId),
            objectMapper.writeValueAsString(playlists),
            ttl(),
        )
    }

    fun evictUserPlaylists(userId: UserId) {
        redisTemplate.delete(CacheKeys.userPlaylists(userId))
    }

    fun evictPlaylist(playlistId: PlaylistId) {
        redisTemplate.delete(CacheKeys.playlist(playlistId))
    }
}
