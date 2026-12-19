package com.sayari.mohamed.musicplayer.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.sayari.mohamed.musicplayer.data.local.db.dao.FolderDao
import com.sayari.mohamed.musicplayer.data.local.db.dao.PlaylistDao
import com.sayari.mohamed.musicplayer.data.local.db.dao.SongDao
import com.sayari.mohamed.musicplayer.data.local.db.dao.YtDao
import com.sayari.mohamed.musicplayer.data.local.db.entity.CustomFolderEntity
import com.sayari.mohamed.musicplayer.data.local.db.entity.FolderEntity
import com.sayari.mohamed.musicplayer.data.local.db.entity.PlaylistEntity
import com.sayari.mohamed.musicplayer.data.local.db.entity.PlaylistSongEntity
import com.sayari.mohamed.musicplayer.data.local.db.entity.SongEntity
import com.sayari.mohamed.musicplayer.data.local.db.entity.YtLinkEntity

@Database(
    entities = [
        SongEntity::class, PlaylistEntity::class, PlaylistSongEntity::class,
        FolderEntity::class, CustomFolderEntity::class, YtLinkEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class SayariDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun folderDao(): FolderDao
    abstract fun ytDao(): YtDao
}
