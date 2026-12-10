package com.poulastaa.kyoku.library.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.poulastaa.common.response.ErrorCode
import com.poulastaa.common.response.KyokuException
import com.poulastaa.kyoku.library.model.dto.DtoSpotifyPlaylist
import com.poulastaa.kyoku.library.model.dto.DtoSpotifyTrack
import com.poulastaa.kyoku.library.model.dto.SpotifyEmbedPage
import com.poulastaa.kyoku.library.utils.DebugUtils
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException

private const val SPOTIFY_EMBED_PLAYLIST_URL = "https://open.spotify.com/embed/playlist/{id}"
private const val SPOTIFY_EMBED_USER_AGENT =
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36"
private const val SPOTIFY_NBSP_ARTIST_SEPARATOR = ",\u00A0"
private val NEXT_DATA_REGEX = Regex(
    """<script id="__NEXT_DATA__"[^>]*>(.*?)</script>""",
    RegexOption.DOT_MATCHES_ALL,
)

/**
 * Reads public playlist tracks from the Spotify embed page (no Web API credentials).
 * Uses Spring RestClient + Jackson ObjectMapper (single JSON serializer across the service).
 */
@Component
class SpotifyClient(
    private val restClient: RestClient,
    private val objectMapper: ObjectMapper,
) {
    fun getPlaylist(spotifyPlaylistId: String): DtoSpotifyPlaylist {
        val html = try {
            restClient.get()
                .uri(SPOTIFY_EMBED_PLAYLIST_URL, spotifyPlaylistId)
                .header(HttpHeaders.USER_AGENT, SPOTIFY_EMBED_USER_AGENT)
                .retrieve()
                .body(String::class.java)
                ?: throw KyokuException(ErrorCode.SERVICE_UNAVAILABLE, "Spotify returned an empty response.")
        } catch (ex: RestClientResponseException) {
            DebugUtils.w("Spotify embed request failed: ${ex.statusCode.value()} for playlist=$spotifyPlaylistId")
            throw when (ex.statusCode) {
                HttpStatus.NOT_FOUND, HttpStatus.BAD_REQUEST ->
                    KyokuException(ErrorCode.NOT_FOUND, "Spotify playlist not found.")
                HttpStatus.TOO_MANY_REQUESTS ->
                    KyokuException(ErrorCode.RATE_LIMITED, "Spotify rate limit reached. Please try again later.")
                else ->
                    KyokuException(ErrorCode.SERVICE_UNAVAILABLE, "Spotify is temporarily unavailable.")
            }
        } catch (ex: KyokuException) {
            throw ex
        } catch (ex: Exception) {
            DebugUtils.e("Spotify embed request failed: ${ex.message}", ex)
            throw KyokuException(ErrorCode.SERVICE_UNAVAILABLE, "Spotify is temporarily unavailable.")
        }

        val entity = parseEmbedPage(html).props?.pageProps?.state?.data?.entity
            ?: throw KyokuException(ErrorCode.NOT_FOUND, "Spotify playlist not found.")

        val tracks = entity.trackList.orEmpty().mapIndexedNotNull { index, track ->
            val title = track.title?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapIndexedNotNull null
            DtoSpotifyTrack(
                position = index,
                title = title,
                artists = parseArtists(track.subtitle),
                album = null,
            )
        }

        DebugUtils.d("Spotify playlist $spotifyPlaylistId fetched: ${tracks.size} tracks")
        return DtoSpotifyPlaylist(
            name = entity.name?.trim()?.takeIf { it.isNotEmpty() },
            tracks = tracks,
        )
    }

    /**
     * Spotify's embed page separates multiple artists with a comma + non-breaking space (",\u00A0"),
     * whereas commas inside a single artist name (e.g. "Tyler, The Creator") use a regular ASCII space.
     */
    private fun parseArtists(subtitle: String?): List<String> {
        val raw = subtitle?.trim()?.takeIf { it.isNotEmpty() } ?: return emptyList()
        val parts = if (raw.contains(SPOTIFY_NBSP_ARTIST_SEPARATOR)) {
            raw.split(SPOTIFY_NBSP_ARTIST_SEPARATOR)
        } else {
            listOf(raw)
        }
        return parts.map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun parseEmbedPage(html: String): SpotifyEmbedPage {
        val json = NEXT_DATA_REGEX.find(html)?.groupValues?.get(1)
            ?: throw KyokuException(ErrorCode.SERVICE_UNAVAILABLE, "Spotify embed data missing.")

        return try {
            objectMapper.readValue(json, SpotifyEmbedPage::class.java)
        } catch (ex: Exception) {
            DebugUtils.e("Spotify embed parse failed: ${ex.message}", ex)
            throw KyokuException(ErrorCode.SERVICE_UNAVAILABLE, "Spotify embed data unreadable.")
        }
    }
}
