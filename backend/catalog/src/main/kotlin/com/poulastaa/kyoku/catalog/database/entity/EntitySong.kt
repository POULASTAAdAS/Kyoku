package com.poulastaa.kyoku.catalog.database.entity

import com.poulastaa.kyoku.catalog.utils.SongId
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.JoinTable
import jakarta.persistence.ManyToMany
import jakarta.persistence.OneToOne
import jakarta.persistence.Table

@Entity
@Table(name = "Song")
class EntitySong(
    @Column(name = "title", nullable = false, length = 150)
    var title: String = "",

    @Column(name = "poster", nullable = true, length = 300)
    var poster: String? = null,

    @Column(name = "master_playlist", nullable = false, length = 300)
    var masterPlaylist: String = "",
) : BaseIdEntity<SongId>() {

    @OneToOne(mappedBy = "song", fetch = FetchType.LAZY)
    var info: EntitySongInfo? = null

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "SongArtist",
        joinColumns = [JoinColumn(name = "song_id")],
        inverseJoinColumns = [JoinColumn(name = "artist_id")],
    )
    var artists: MutableSet<EntityArtist> = mutableSetOf()

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "SongAlbum",
        joinColumns = [JoinColumn(name = "song_id")],
        inverseJoinColumns = [JoinColumn(name = "album_id")],
    )
    var albums: MutableSet<EntityAlbum> = mutableSetOf()
}
