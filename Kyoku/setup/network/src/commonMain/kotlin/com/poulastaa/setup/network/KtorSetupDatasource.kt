package com.poulastaa.setup.network

import com.poulastaa.common.domain.model.DtoFullPlaylist
import com.poulastaa.common.domain.result.ApiError
import com.poulastaa.common.domain.result.AppResult
import com.poulastaa.common.domain.result.map
import com.poulastaa.common.network.ApiEndpoints
import com.poulastaa.common.network.ApiRequestType
import com.poulastaa.common.network.req
import com.poulastaa.setup.domain.SetupRemoteDatasource
import com.poulastaa.setup.network.model.FullPlaylistResponse
import com.poulastaa.setup.network.model.ImportPlaylistRequest
import com.poulastaa.setup.network.model.PlaylistResponse
import io.ktor.client.HttpClient
import org.koin.core.annotation.Single

@Single(binds = [SetupRemoteDatasource::class])
class KtorSetupDatasource(
    private val client: HttpClient,
) : SetupRemoteDatasource {
    override suspend fun importPlaylist(
        spotifyPlaylistId: String,
        force: Boolean,
    ): AppResult<DtoFullPlaylist, ApiError> =
        client.req<ImportPlaylistRequest, FullPlaylistResponse, ApiError.Network>(
            route = ApiEndpoints.Setup.IMPORT_PLAYLIST,
            type = ApiRequestType.POST,
            body = ImportPlaylistRequest(spotifyPlaylistId, force),
        ).map(FullPlaylistResponse::toDto)

    override suspend fun getPlaylists(): AppResult<List<DtoFullPlaylist>, ApiError> =
        client.req<Unit, List<PlaylistResponse>, ApiError.Network>(
            route = ApiEndpoints.Setup.GET_PLAYLISTS,
            type = ApiRequestType.GET,
        ).map { playlists ->
            playlists.map { playlist ->
                DtoFullPlaylist(
                    playlist = playlist.toDto(),
                    songs = emptyList(),
                )
            }
        }

    override suspend fun getPlaylist(playlistId: String): AppResult<DtoFullPlaylist, ApiError> =
        client.req<Unit, FullPlaylistResponse, ApiError.Network>(
            route = ApiEndpoints.Setup.getPlaylist(playlistId),
            type = ApiRequestType.GET,
        ).map(FullPlaylistResponse::toDto)
}
