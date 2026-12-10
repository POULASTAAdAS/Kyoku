package com.poulastaa.kyoku.library.utils

import com.poulastaa.common.proto.ResponseSong as ProtoResponseSong
import com.poulastaa.kyoku.library.database.document.DocumentPlaylist
import com.poulastaa.kyoku.library.model.response.ResponseAlbumSummary
import com.poulastaa.kyoku.library.model.response.ResponseArtistSummary
import com.poulastaa.kyoku.library.model.response.ResponsePlaylist
import com.poulastaa.kyoku.library.model.response.ResponseSong

fun DocumentPlaylist.toResponsePlaylist(): ResponsePlaylist = ResponsePlaylist(
    id = requireNotNull(id) { "Playlist document ID must not be null" },
    name = name,
    description = description,
    coverImage = coverImage,
    isPublic = isPublic,
    spotifyPlaylistId = spotifyPlaylistId,
    trackCount = songIds.size,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ProtoResponseSong.toResponseSong(): ResponseSong = ResponseSong(
    id = id,
    title = title,
    poster = if (hasPoster()) poster else null,
    releaseYear = releaseYear,
    composer = if (hasComposer()) composer else null,
    popularity = popularity,
    artists = artistsList.map { artist ->
        ResponseArtistSummary(
            id = artist.id,
            name = artist.name,
            coverImage = if (artist.hasCoverImage()) artist.coverImage else null,
        )
    },
    album = if (hasAlbum()) ResponseAlbumSummary(
        id = album.id,
        name = album.name,
    )
    else null
)
