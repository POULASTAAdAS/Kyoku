package com.poulastaa.kyoku.catalog.database.repository

import com.poulastaa.kyoku.catalog.database.entity.EntityAlbum
import com.poulastaa.kyoku.catalog.database.entity.EntityArtist
import com.poulastaa.kyoku.catalog.database.entity.EntityGenre
import com.poulastaa.kyoku.catalog.database.entity.EntitySong
import com.poulastaa.kyoku.catalog.utils.AlbumId
import com.poulastaa.kyoku.catalog.utils.ArtistId
import com.poulastaa.kyoku.catalog.utils.GenreId
import com.poulastaa.kyoku.catalog.utils.SongId
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository

interface GenreDataSource : JpaRepository<EntityGenre, GenreId> {
    fun findAllByOrderByPopularityDesc(pageable: Pageable): Page<EntityGenre>
}

interface ArtistDataSource : JpaRepository<EntityArtist, ArtistId> {
    fun findAllByOrderByFollowersDesc(pageable: Pageable): Page<EntityArtist>
}

interface AlbumDataSource : JpaRepository<EntityAlbum, AlbumId>

interface SongDataSource : JpaRepository<EntitySong, SongId> {
    @EntityGraph(attributePaths = ["info", "artists", "albums"])
    fun findAllByIdIn(ids: Collection<SongId>): List<EntitySong>
}
