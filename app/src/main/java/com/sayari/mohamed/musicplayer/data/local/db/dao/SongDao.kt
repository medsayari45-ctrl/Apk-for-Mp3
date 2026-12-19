package com.sayari.mohamed.musicplayer.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sayari.mohamed.musicplayer.data.local.db.entity.SongEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {
    @Query("SELECT * FROM songs ORDER BY title COLLATE NOCASE")
    fun observeAll(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun getById(id: Long): SongEntity?

    @Query("SELECT * FROM songs WHERE isFav = 1 ORDER BY title COLLATE NOCASE")
    fun observeFav(): Flow<List<SongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(songs: List<SongEntity>)

    @Update
    suspend fun update(song: SongEntity)

    @Query("UPDATE songs SET isFav = :fav WHERE id IN (:ids)")
    suspend fun setFav(ids: List<Long>, fav: Boolean)

    @Query("UPDATE songs SET isHidden = :hidden WHERE id IN (:ids)")
    suspend fun setHidden(ids: List<Long>, hidden: Boolean)

    @Query("UPDATE songs SET playCount = playCount + 1, lastPlayed = :time WHERE id = :id")
    suspend fun incrementPlay(id: Long, time: Long)

    @Query("UPDATE songs SET playCount = 0, lastPlayed = 0")
    suspend fun clearStats()

    @Query("UPDATE songs SET customTitle = :title, customArtist = :artist WHERE id = :id")
    suspend fun setTag(id: Long, title: String?, artist: String?)

    @Query("UPDATE songs SET coverPath = :path WHERE id = :id")
    suspend fun setCover(id: Long, path: String?)

    @Query("DELETE FROM songs")
    suspend fun clearAll()
}
