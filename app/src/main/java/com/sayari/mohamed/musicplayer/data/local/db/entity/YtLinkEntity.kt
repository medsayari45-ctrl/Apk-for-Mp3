package com.sayari.mohamed.musicplayer.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "yt_links")
data class YtLinkEntity(
    @PrimaryKey val id: String,
    val list: Boolean,
    val title: String,
    val addedAt: Long = System.currentTimeMillis()
)
