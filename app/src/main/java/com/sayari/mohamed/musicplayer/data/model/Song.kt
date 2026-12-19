package com.sayari.mohamed.musicplayer.data.model

/**
 * أغنية — نموذج أساسي
 * @author SAYARI Mohamed
 */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val genre: String,
    val uri: String,
    val duration: Long,
    val album: String,
    val added: Long
)
