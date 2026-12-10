package com.poulastaa.kyoku.catalog.database.entity

import com.poulastaa.kyoku.catalog.utils.ArtistId
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.OneToOne
import jakarta.persistence.Table

@Entity
@Table(name = "Artist")
class EntityArtist(
    @Column(name = "name", nullable = false, unique = true, length = 100)
    var name: String = "",

    @Column(name = "cover_image", nullable = true, length = 200)
    var coverImage: String? = null,

    @Column(name = "followers", nullable = false)
    var followers: Long = 0,
) : BaseIdEntity<ArtistId>() {

    @OneToOne(mappedBy = "artist", fetch = FetchType.LAZY)
    var info: EntityArtistInfo? = null
}
