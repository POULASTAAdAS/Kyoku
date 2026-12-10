package com.poulastaa.kyoku.catalog.database.entity

import com.poulastaa.kyoku.catalog.utils.ArtistId
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.MapsId
import jakarta.persistence.OneToOne
import jakarta.persistence.Table
import java.time.LocalDate

@Entity
@Table(name = "ArtistInfo")
class EntityArtistInfo(
    @Id
    @Column(name = "artist_id")
    var artistId: ArtistId? = null,

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "artist_id")
    var artist: EntityArtist? = null,

    @Column(name = "biography", columnDefinition = "TEXT")
    var biography: String? = null,

    @Column(name = "birth_date")
    var birthDate: LocalDate? = null,

    @Column(name = "monthly_listeners")
    var monthlyListeners: Long = 0,
)
