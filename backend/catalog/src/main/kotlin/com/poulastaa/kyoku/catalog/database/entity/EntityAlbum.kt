package com.poulastaa.kyoku.catalog.database.entity

import com.poulastaa.kyoku.catalog.utils.AlbumId
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "Album")
class EntityAlbum(
    @Column(name = "name", nullable = false, unique = true, length = 100)
    var name: String = "",

    @Column(name = "popularity", nullable = false)
    var popularity: Long = 0,
) : BaseIdEntity<AlbumId>()
