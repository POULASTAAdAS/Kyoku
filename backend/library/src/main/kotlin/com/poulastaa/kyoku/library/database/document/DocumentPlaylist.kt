package com.poulastaa.kyoku.library.database.document

import com.poulastaa.kyoku.library.utils.PlaylistId
import com.poulastaa.kyoku.library.utils.SongId
import com.poulastaa.kyoku.library.utils.UserId
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.mongodb.core.mapping.Document
import java.time.Instant

@Document(collection = "playlists")
data class DocumentPlaylist(
    @Id
    val id: PlaylistId? = null,
    val userId: UserId,
    val name: String,
    val description: String? = null,
    val coverImage: String? = null,
    val isPublic: Boolean = false,
    /** Ordered list of catalog song IDs preserving playlist track order. */
    val songIds: List<SongId> = emptyList(),
    val spotifyPlaylistId: String? = null,
    @CreatedDate
    val createdAt: Instant? = null,
    @LastModifiedDate
    val updatedAt: Instant? = null,
)
