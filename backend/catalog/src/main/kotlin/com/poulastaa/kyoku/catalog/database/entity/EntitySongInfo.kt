package com.poulastaa.kyoku.catalog.database.entity

import com.poulastaa.kyoku.catalog.utils.SongId
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.MapsId
import jakarta.persistence.OneToOne
import jakarta.persistence.Table

@Entity
@Table(name = "SongInfo")
class EntitySongInfo(
    @Id
    @Column(name = "song_id")
    var songId: SongId? = null,

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "song_id")
    var song: EntitySong? = null,

    @Column(name = "release_year", nullable = false)
    var releaseYear: Int = 0,

    @Column(name = "composer", nullable = true, length = 200)
    var composer: String? = null,

    @Column(name = "popularity", nullable = false)
    var popularity: Long = 0,
)
