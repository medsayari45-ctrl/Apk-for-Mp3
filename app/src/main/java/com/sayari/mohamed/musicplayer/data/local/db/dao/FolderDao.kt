package com.sayari.mohamed.musicplayer.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sayari.mohamed.musicplayer.data.local.db.entity.CustomFolderEntity
import com.sayari.mohamed.musicplayer.data.local.db.entity.FolderEntity

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders")
    suspend fun getAll(): List<FolderEntity>

    @Query("SELECT folderName FROM folders WHERE songId = :songId")
    suspend fun folderOf(songId: Long): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun move(songs: List<FolderEntity>)

    @Query("DELETE FROM folders WHERE songId IN (:ids)")
    suspend fun removeMoved(ids: List<Long>)

    @Query("DELETE FROM folders WHERE folderName = :name")
    suspend fun removeFolder(name: String)

    @Query("SELECT * FROM custom_folders")
    suspend fun customFolders(): List<CustomFolderEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addCustomFolder(folder: CustomFolderEntity)

    @Query("DELETE FROM custom_folders WHERE name = :name")
    suspend fun removeCustomFolder(name: String)
}
