package com.poulastaa.kyoku.catalog.database.entity

import com.poulastaa.kyoku.catalog.utils.GenreId
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "Genre")
class EntityGenre(
    @Column(name = "name", nullable = false, unique = true, length = 60)
    var name: String = "",

    @Column(name = "cover_image", nullable = true, length = 200)
    var coverImage: String? = null,

    @Column(name = "popularity", nullable = false)
    var popularity: Long = 0,
) : BaseIdEntity<GenreId>()
