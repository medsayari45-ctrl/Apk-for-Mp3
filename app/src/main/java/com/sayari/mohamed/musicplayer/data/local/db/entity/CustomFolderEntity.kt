package com.sayari.mohamed.musicplayer.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_folders")
data class CustomFolderEntity(
    @PrimaryKey val name: String
)
