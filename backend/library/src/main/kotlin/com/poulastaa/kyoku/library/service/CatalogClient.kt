package com.poulastaa.kyoku.library.service

import com.poulastaa.common.proto.CatalogInternalServiceGrpc.CatalogInternalServiceBlockingStub
import com.poulastaa.common.proto.RequestGetSongsByIds
import com.poulastaa.common.proto.RequestMatchSongs
import com.poulastaa.common.proto.Track
import com.poulastaa.kyoku.library.config.LibraryProperties
import com.poulastaa.kyoku.library.model.dto.DtoSpotifyTrack
import com.poulastaa.kyoku.library.model.response.ResponseSong
import com.poulastaa.kyoku.library.utils.DebugUtils
import com.poulastaa.kyoku.library.utils.SongId
import com.poulastaa.kyoku.library.utils.UserId
import com.poulastaa.kyoku.library.utils.toResponseSong
import net.devh.boot.grpc.client.inject.GrpcClient
import org.springframework.stereotype.Service

interface CatalogClient {
    fun matchSongs(userId: UserId, tracks: List<DtoSpotifyTrack>): List<SongId>
    fun getSongsByIds(userId: UserId, songIds: List<SongId>): List<ResponseSong>
}

@Service
class GrpcCatalogClient(
    private val properties: LibraryProperties,
) : CatalogClient {

    // TODO [Step 4 - Catalog gRPC]: Wire kyoku-proto gRPC client to catalog for matchSongs() and getSongsByIds() hydration; remove temporary stub/fallback once catalog is up.
    @GrpcClient("catalog")
    private var catalogStub: CatalogInternalServiceBlockingStub? = null

    override fun matchSongs(userId: UserId, tracks: List<DtoSpotifyTrack>): List<SongId> {
        if (tracks.isEmpty()) return emptyList()

        if (!properties.catalog.grpcEnabled || catalogStub == null) {
            DebugUtils.w("Catalog gRPC disabled (Step 4 pending); returning empty match list for ${tracks.size} tracks.")
            return emptyList()
        }

        val request = RequestMatchSongs.newBuilder()
            .setUserId(userId)
            .addAllTracks(
                tracks.map { track ->
                    Track.newBuilder()
                        .setPosition(track.position)
                        .setTitle(track.title)
                        .addAllArtists(track.artists)
                        .apply { track.album?.let { setAlbum(it) } }
                        .build()
                }
            )
            .build()

        val response = catalogStub!!.matchSongs(request)
        return response.matchesList
            .sortedBy { it.position }
            .map { it.songId }
            .distinct()
    }

    override fun getSongsByIds(userId: UserId, songIds: List<SongId>): List<ResponseSong> {
        if (songIds.isEmpty()) return emptyList()

        if (!properties.catalog.grpcEnabled || catalogStub == null) {
            DebugUtils.w("Catalog gRPC disabled (Step 4 pending); skipping hydration for ${songIds.size} songIds.")
            return emptyList()
        }

        val request = RequestGetSongsByIds.newBuilder()
            .setUserId(userId)
            .addAllSongIds(songIds)
            .build()

        val songsById = catalogStub!!.getSongsByIds(request)
            .songsList
            .associate { it.id to it.toResponseSong() }

        // Preserve playlist track order
        return songIds.mapNotNull { songsById[it] }
    }
}
