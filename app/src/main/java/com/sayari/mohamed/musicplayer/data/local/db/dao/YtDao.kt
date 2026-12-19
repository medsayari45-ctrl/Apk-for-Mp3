package com.sayari.mohamed.musicplayer.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sayari.mohamed.musicplayer.data.local.db.entity.YtLinkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface YtDao {
    @Query("SELECT * FROM yt_links ORDER BY addedAt DESC LIMIT 20")
    fun observeAll(): Flow<List<YtLinkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(link: YtLinkEntity)

    @Query("DELETE FROM yt_links WHERE id = :id")
    suspend fun delete(id: String)
}
