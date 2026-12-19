package com.sayari.mohamed.musicplayer.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sayari.mohamed.musicplayer.data.local.db.entity.PlaylistEntity
import com.sayari.mohamed.musicplayer.data.local.db.entity.PlaylistSongEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY name")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun create(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE name = :name")
    suspend fun delete(name: String)

    @Query("DELETE FROM playlist_songs WHERE playlistName = :name")
    suspend fun deleteSongs(name: String)

    @Query("SELECT * FROM playlist_songs WHERE playlistName = :name ORDER BY position")
    fun observeSongs(name: String): Flow<List<PlaylistSongEntity>>

    @Query("SELECT MAX(position) FROM playlist_songs WHERE playlistName = :name")
    suspend fun maxPosition(name: String): Int?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addSongs(songs: List<PlaylistSongEntity>)

    @Query("DELETE FROM playlist_songs WHERE playlistName = :name AND songId IN (:songIds)")
    suspend fun removeSongs(name: String, songIds: List<Long>)

    @Query("UPDATE playlists SET name = :newName WHERE name = :oldName")
    suspend fun rename(oldName: String, newName: String)

    @Query("UPDATE playlist_songs SET playlistName = :newName WHERE playlistName = :oldName")
    suspend fun renameSongs(oldName: String, newName: String)

    @Update
    suspend fun updateSong(song: PlaylistSongEntity)

    @Query("SELECT * FROM playlist_songs WHERE playlistName = :name ORDER BY position")
    suspend fun getSongsOnce(name: String): List<PlaylistSongEntity>
}
