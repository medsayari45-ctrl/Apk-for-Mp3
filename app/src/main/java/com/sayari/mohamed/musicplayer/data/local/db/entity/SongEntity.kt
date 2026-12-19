package com.sayari.mohamed.musicplayer.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val uri: String,
    val duration: Long,
    val added: Long,
    val isFav: Boolean = false,
    val isHidden: Boolean = false,
    val playCount: Int = 0,
    val lastPlayed: Long = 0L,
    val customTitle: String? = null,
    val customArtist: String? = null,
    val coverPath: String? = null
)
