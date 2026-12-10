package com.poulastaa.kyoku.library.database.repository

import com.poulastaa.kyoku.library.database.document.DocumentPlayHistory
import com.poulastaa.kyoku.library.database.document.DocumentPlaylist
import com.poulastaa.kyoku.library.database.document.DocumentUserLibrary
import com.poulastaa.kyoku.library.utils.PlaylistId
import com.poulastaa.kyoku.library.utils.UserId
import org.springframework.data.mongodb.repository.MongoRepository

interface PlaylistDataSource : MongoRepository<DocumentPlaylist, PlaylistId> {
    fun findAllByUserIdOrderByUpdatedAtDesc(userId: UserId): List<DocumentPlaylist>
    fun findByIdAndUserId(id: PlaylistId, userId: UserId): DocumentPlaylist?
    fun findByUserIdAndSpotifyPlaylistId(userId: UserId, spotifyPlaylistId: String): DocumentPlaylist?
    fun deleteByIdAndUserId(id: PlaylistId, userId: UserId): Long
}

interface UserLibraryDataSource : MongoRepository<DocumentUserLibrary, String> {
    fun findByUserId(userId: UserId): DocumentUserLibrary?
}

interface PlayHistoryDataSource : MongoRepository<DocumentPlayHistory, String> {
    fun findTop50ByUserIdOrderByPlayedAtDesc(userId: UserId): List<DocumentPlayHistory>
}
