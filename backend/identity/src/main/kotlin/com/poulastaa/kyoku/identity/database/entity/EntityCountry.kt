package com.poulastaa.kyoku.identity.database.entity

import com.poulastaa.kyoku.identity.utils.CountryId
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "Country")
class EntityCountry(
    @Column(name = "country", nullable = false, unique = true, length = 40)
    var country: String = "",

    @Column(name = "code", nullable = false, unique = true, length = 4)
    var code: String = "",
) : BaseIdEntity<CountryId>()
