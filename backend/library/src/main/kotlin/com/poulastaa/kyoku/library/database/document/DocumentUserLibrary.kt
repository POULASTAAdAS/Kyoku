package com.poulastaa.kyoku.library.database.document

import com.poulastaa.kyoku.library.utils.AlbumId
import com.poulastaa.kyoku.library.utils.ArtistId
import com.poulastaa.kyoku.library.utils.GenreId
import com.poulastaa.kyoku.library.utils.SongId
import com.poulastaa.kyoku.library.utils.UserId
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.mongodb.core.mapping.Document
import java.time.Instant

@Document(collection = "user_library")
data class DocumentUserLibrary(
    @Id
    val id: String? = null,
    val userId: UserId,
    val likedSongIds: List<SongId> = emptyList(),
    val followedArtistIds: List<ArtistId> = emptyList(),
    val savedAlbumIds: List<AlbumId> = emptyList(),
    val genreIds: List<GenreId> = emptyList(),
    @CreatedDate
    val createdAt: Instant? = null,
    @LastModifiedDate
    val updatedAt: Instant? = null,
)
