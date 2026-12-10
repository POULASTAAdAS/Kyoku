package com.poulastaa.kyoku.catalog.service

import com.poulastaa.common.response.ErrorCode
import com.poulastaa.common.response.KyokuException
import com.poulastaa.kyoku.catalog.config.CatalogProperties
import com.poulastaa.kyoku.catalog.database.repository.SongDataSource
import com.poulastaa.kyoku.catalog.model.response.ResponseStreamUrl
import com.poulastaa.kyoku.catalog.utils.DebugUtils
import com.poulastaa.kyoku.catalog.utils.SongId
import com.poulastaa.kyoku.catalog.utils.UserId
import org.springframework.stereotype.Service
import org.springframework.web.util.UriUtils
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Instant
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Builds short-lived HMAC-signed HLS URLs served by kyoku-media-nginx.
 *
 * URL: <base-url>/<expires>/<uid>/<token>/master/<encoded_song_dir>/<encoded_file>
 * token = base64url(HMAC-SHA256(secret, "<expires>:<uid>:/master/<song_dir>/")), no padding.
 */
@Service
class SongStreamService(
    private val songDataSource: SongDataSource,
    private val cacheService: CacheService,
    private val properties: CatalogProperties,
) {
    fun getStreamUrl(
        songId: SongId,
        userId: UserId,
    ): ResponseStreamUrl {
        val relPath = cacheService.getSongMasterPlaylist(songId)
            ?: songDataSource.findById(songId).orElseThrow {
                KyokuException(ErrorCode.NOT_FOUND, "Song $songId not found.")
            }.masterPlaylist.also { cacheService.cacheSongMasterPlaylist(songId, it) }

        val match = MASTER_PLAYLIST_PATTERN.matchEntire(relPath)
            ?: run {
                DebugUtils.e("Song $songId has malformed master_playlist path: $relPath")
                throw KyokuException(ErrorCode.INTERNAL_ERROR, "Song stream path is misconfigured.")
            }

        val songDir = match.groupValues[1]
        val fileName = match.groupValues[2]

        // Derive uid from X-User-Id (UUID) instead of email
        val uid = sha256Hex(userId).substring(0, UID_LENGTH)
        val expires = Instant.now().epochSecond + properties.media.tokenTtlSeconds
        val token = hmacSha256Base64Url("$expires:$uid:/master/$songDir/")

        // Percent-encode path segments so special chars like '#' (e.g., row 60019) don't break URLs
        val encodedDir = UriUtils.encodePathSegment(songDir, StandardCharsets.UTF_8)
        val encodedFile = UriUtils.encodePathSegment(fileName, StandardCharsets.UTF_8)

        return ResponseStreamUrl(
            url = "${properties.media.baseUrl.removeSuffix("/")}/$expires/$uid/$token/master/$encodedDir/$encodedFile",
            expiresAtSec = expires,
        )
    }

    private fun sha256Hex(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(StandardCharsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

    private fun hmacSha256Base64Url(data: String): String {
        val mac = Mac.getInstance(HMAC_ALGORITHM).apply {
            init(SecretKeySpec(properties.media.tokenSecret.toByteArray(StandardCharsets.UTF_8), HMAC_ALGORITHM))
        }
        return Base64.getUrlEncoder().withoutPadding()
            .encodeToString(mac.doFinal(data.toByteArray(StandardCharsets.UTF_8)))
    }

    private companion object {
        const val HMAC_ALGORITHM = "HmacSHA256"
        const val UID_LENGTH = 16
        val MASTER_PLAYLIST_PATTERN = Regex("^master/([^/]+)/([^/]+\\.m3u8)$")
    }
}
