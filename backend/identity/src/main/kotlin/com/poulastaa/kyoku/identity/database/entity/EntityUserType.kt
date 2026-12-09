package com.poulastaa.kyoku.identity.database.entity

import com.poulastaa.kyoku.identity.utils.UserTypeId
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "UserType")
class EntityUserType(
    @Column(name = "type", nullable = false, unique = true, length = 8)
    var type: String = "",
) : BaseIdEntity<UserTypeId>()
