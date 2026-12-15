package com.poulastaa.kyoku.catalog.utils

import com.poulastaa.common.proto.ResponseAlbumSummary as ProtoAlbumSummary
import com.poulastaa.common.proto.ResponseArtistSummary as ProtoArtistSummary
import com.poulastaa.common.proto.ResponseSong as ProtoResponseSong
import com.poulastaa.kyoku.catalog.database.entity.EntityArtist
import com.poulastaa.kyoku.catalog.database.entity.EntityGenre
import com.poulastaa.kyoku.catalog.database.entity.EntitySong
import com.poulastaa.kyoku.catalog.model.response.ResponseAlbumSummary
import com.poulastaa.kyoku.catalog.model.response.ResponseArtist
import com.poulastaa.kyoku.catalog.model.response.ResponseArtistSummary
import com.poulastaa.kyoku.catalog.model.response.ResponseGenre
import com.poulastaa.kyoku.catalog.model.response.ResponseSong

fun EntityGenre.toResponseGenre(): ResponseGenre = ResponseGenre(
    id = requireNotNull(id),
    name = name,
    coverImage = coverImage,
    popularity = popularity,
)

fun EntityArtist.toResponseArtist(): ResponseArtist = ResponseArtist(
    id = requireNotNull(id),
    name = name,
    coverImage = coverImage,
    followers = followers,
    biography = info?.biography,
    birthDate = info?.birthDate,
    monthlyListeners = info?.monthlyListeners ?: 0,
)

fun EntitySong.toResponseSong(): ResponseSong = ResponseSong(
    id = requireNotNull(id),
    title = title,
    poster = poster,
    releaseYear = info?.releaseYear ?: 0,
    composer = info?.composer,
    popularity = info?.popularity ?: 0,
    artists = artists.map {
        ResponseArtistSummary(
            id = requireNotNull(it.id),
            name = it.name,
            coverImage = it.coverImage,
        )
    },
    album = albums.firstOrNull()?.let {
        ResponseAlbumSummary(
            id = requireNotNull(it.id),
            name = it.name,
        )
    },
)

fun EntitySong.toProtoSong(): ProtoResponseSong = ProtoResponseSong.newBuilder()
    .setId(requireNotNull(id))
    .setTitle(title)
    .apply { this@toProtoSong.poster?.let { setPoster(it) } }
    .setReleaseYear(info?.releaseYear ?: 0)
    .apply { info?.composer?.let { setComposer(it) } }
    .setPopularity(info?.popularity ?: 0)
    .addAllArtists(
        artists.map { artist ->
            ProtoArtistSummary.newBuilder()
                .setId(requireNotNull(artist.id))
                .setName(artist.name)
                .apply { artist.coverImage?.let { setCoverImage(it) } }
                .build()
        }
    )
    .apply {
        albums.firstOrNull()?.let { album ->
            setAlbum(
                ProtoAlbumSummary.newBuilder()
                    .setId(requireNotNull(album.id))
                    .setName(album.name)
                    .build()
            )
        }
    }
    .build()
