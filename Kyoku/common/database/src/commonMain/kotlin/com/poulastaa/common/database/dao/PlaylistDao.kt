package com.poulastaa.common.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.poulastaa.common.database.entity.PlaylistEntity
import com.poulastaa.common.database.entity.PlaylistSongEntity
import com.poulastaa.common.database.entity.PlaylistVisibilityEntity
import com.poulastaa.common.database.entity.relation.SongWithRelations
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PlaylistDao {
    @Upsert
    abstract suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Upsert
    abstract suspend fun upsertPlaylistSongs(links: List<PlaylistSongEntity>)

    @Query("DELETE FROM playlist_song WHERE playlistId = :playlistId")
    abstract suspend fun deletePlaylistSongs(playlistId: String)

    @Query("DELETE FROM playlist_song WHERE playlistId = :playlistId AND songId = :songId")
    abstract suspend fun removeSong(playlistId: String, songId: Long)

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM playlist_song WHERE playlistId = :playlistId")
    abstract suspend fun getNextPosition(playlistId: String): Int

    @Query("UPDATE playlist SET name = :name WHERE id = :playlistId")
    abstract suspend fun rename(playlistId: String, name: String)

    @Query("UPDATE playlist SET visibility = :visibility WHERE id = :playlistId")
    abstract suspend fun updateVisibility(playlistId: String, visibility: PlaylistVisibilityEntity)

    @Query("DELETE FROM playlist WHERE id = :playlistId")
    abstract suspend fun deletePlaylist(playlistId: String)

    @Query("DELETE FROM playlist WHERE id NOT IN (:playlistIds)")
    abstract suspend fun deletePlaylistsNotIn(playlistIds: List<String>)

    @Query("DELETE FROM playlist")
    abstract suspend fun deleteAllPlaylists()

    @Query("SELECT * FROM playlist ORDER BY name")
    abstract fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist ORDER BY name")
    abstract suspend fun getPlaylists(): List<PlaylistEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM playlist WHERE spotifyPlaylistId = :spotifyPlaylistId)")
    abstract suspend fun isSpotifyPlaylistImported(spotifyPlaylistId: String): Boolean

    @Transaction
    @Query(
        """
        SELECT song.* FROM song
        INNER JOIN playlist_song ON playlist_song.songId = song.id
        WHERE playlist_song.playlistId = :playlistId
        ORDER BY playlist_song.position
        """
    )
    abstract suspend fun getPlaylistSongs(playlistId: String): List<SongWithRelations>

    @Query("SELECT * FROM playlist WHERE id = :playlistId")
    abstract fun observePlaylist(playlistId: String): Flow<PlaylistEntity?>

    @Transaction
    @Query(
        """
        SELECT song.* FROM song
        INNER JOIN playlist_song ON playlist_song.songId = song.id
        WHERE playlist_song.playlistId = :playlistId
        ORDER BY playlist_song.position
        """
    )
    abstract fun observePlaylistSongs(playlistId: String): Flow<List<SongWithRelations>>

    /** Replaces the playlist row and its song order. Songs must already be stored via [SongDao]. */
    @Transaction
    open suspend fun replacePlaylist(
        playlist: PlaylistEntity,
        songIds: List<Long>,
        addedAt: Long,
    ) {
        upsertPlaylist(playlist)
        deletePlaylistSongs(playlist.id)
        upsertPlaylistSongs(
            songIds.distinct().mapIndexed { index, songId ->
                PlaylistSongEntity(
                    playlistId = playlist.id,
                    songId = songId,
                    position = index,
                    addedAt = addedAt,
                )
            }
        )
    }

    /** Replaces every stored playlist with [playlists]; ones not in it are deleted. Songs must already be stored via [SongDao]. */
    @Transaction
    open suspend fun replaceAllPlaylists(
        playlists: List<Pair<PlaylistEntity, List<Long>>>,
        addedAt: Long,
    ) {
        if (playlists.isEmpty()) deleteAllPlaylists()
        else deletePlaylistsNotIn(playlists.map { it.first.id })

        playlists.forEach { (playlist, songIds) ->
            if (songIds.isEmpty()) upsertPlaylist(playlist)
            else replacePlaylist(playlist, songIds, addedAt)
        }
    }

    @Transaction
    open suspend fun addSong(playlistId: String, songId: Long, addedAt: Long) {
        upsertPlaylistSongs(
            listOf(
                PlaylistSongEntity(
                    playlistId = playlistId,
                    songId = songId,
                    position = getNextPosition(playlistId),
                    addedAt = addedAt,
                )
            )
        )
    }

    @Transaction
    open suspend fun reorder(playlistId: String, songIds: List<Long>, addedAt: Long) {
        deletePlaylistSongs(playlistId)
        upsertPlaylistSongs(
            songIds.distinct().mapIndexed { index, songId ->
                PlaylistSongEntity(playlistId, songId, index, addedAt)
            }
        )
    }
}
