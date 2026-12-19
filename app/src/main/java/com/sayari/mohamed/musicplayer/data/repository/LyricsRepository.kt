package com.sayari.mohamed.musicplayer.data.repository

import android.content.Context
import com.sayari.mohamed.musicplayer.data.model.Song
import com.sayari.mohamed.musicplayer.util.Lyrics
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LyricsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun load(song: Song): List<Lyrics.Line> =
        withContext(Dispatchers.IO) { Lyrics.load(context, song) }

    suspend fun save(songId: Long, text: String) =
        withContext(Dispatchers.IO) { Lyrics.saved(context, songId).writeText(text) }

    fun parse(text: String): List<Lyrics.Line> = Lyrics.parse(text)
}
