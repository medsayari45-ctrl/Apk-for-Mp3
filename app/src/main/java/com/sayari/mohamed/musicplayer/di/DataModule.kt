package com.sayari.mohamed.musicplayer.di

import android.content.Context
import androidx.room.Room
import com.sayari.mohamed.musicplayer.data.local.db.SayariDatabase
import com.sayari.mohamed.musicplayer.data.local.db.dao.FolderDao
import com.sayari.mohamed.musicplayer.data.local.db.dao.PlaylistDao
import com.sayari.mohamed.musicplayer.data.local.db.dao.SongDao
import com.sayari.mohamed.musicplayer.data.local.db.dao.YtDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SayariDatabase =
        Room.databaseBuilder(context, SayariDatabase::class.java, "sayari.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideSongDao(db: SayariDatabase): SongDao = db.songDao()

    @Provides
    fun providePlaylistDao(db: SayariDatabase): PlaylistDao = db.playlistDao()

    @Provides
    fun provideFolderDao(db: SayariDatabase): FolderDao = db.folderDao()

    @Provides
    fun provideYtDao(db: SayariDatabase): YtDao = db.ytDao()
}
