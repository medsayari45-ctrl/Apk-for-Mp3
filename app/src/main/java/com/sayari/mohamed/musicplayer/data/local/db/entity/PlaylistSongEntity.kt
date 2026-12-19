package com.sayari.mohamed.musicplayer.data.local.db.entity

import androidx.room.Entity

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistName", "songId"]
)
data class PlaylistSongEntity(
    val playlistName: String,
    val songId: Long,
    val position: Int
)
