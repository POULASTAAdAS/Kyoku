package com.poulastaa.kyoku.library.database.document

import com.poulastaa.kyoku.library.utils.SongId
import com.poulastaa.kyoku.library.utils.UserId
import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document
import java.time.Instant

@Document(collection = "play_history")
data class DocumentPlayHistory(
    @Id
    val id: String? = null,
    val userId: UserId,
    val songId: SongId,
    val playedAt: Instant,
    val durationPlayedMs: Long? = null,
)
