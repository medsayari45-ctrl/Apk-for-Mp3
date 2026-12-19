package com.sayari.mohamed.musicplayer.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val songId: Long,
    val folderName: String
)
