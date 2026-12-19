package com.sayari.mohamed.musicplayer.data.repository

import com.sayari.mohamed.musicplayer.data.local.db.SayariDatabase
import com.sayari.mohamed.musicplayer.data.local.db.entity.PlaylistEntity
import com.sayari.mohamed.musicplayer.data.local.db.entity.PlaylistSongEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaylistRepository @Inject constructor(
    private val db: SayariDatabase
) {
    fun observeAll(): Flow<List<PlaylistEntity>> = db.playlistDao().observeAll()

    suspend fun create(name: String): Boolean {
        return db.playlistDao().create(PlaylistEntity(name)) != -1L
    }

    suspend fun delete(name: String) {
        db.playlistDao().deleteSongs(name)
        db.playlistDao().delete(name)
    }

    suspend fun addSongs(name: String, songIds: List<Long>) {
        val maxPos = db.playlistDao().maxPosition(name) ?: -1
        val entities = songIds.mapIndexed { i, id ->
            PlaylistSongEntity(name, id, maxPos + i + 1)
        }
        db.playlistDao().addSongs(entities)
    }

    suspend fun removeSongs(name: String, songIds: List<Long>) {
        db.playlistDao().removeSongs(name, songIds)
    }

    suspend fun rename(oldName: String, newName: String): Boolean {
        return try {
            db.playlistDao().rename(oldName, newName)
            db.playlistDao().renameSongs(oldName, newName)
            true
        } catch (e: Exception) { false }
    }
}
