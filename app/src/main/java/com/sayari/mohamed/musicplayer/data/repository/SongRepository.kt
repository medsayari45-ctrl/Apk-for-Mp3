package com.sayari.mohamed.musicplayer.data.repository

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.sayari.mohamed.musicplayer.data.local.db.SayariDatabase
import com.sayari.mohamed.musicplayer.data.local.db.entity.SongEntity
import com.sayari.mohamed.musicplayer.data.model.Song
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SongRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: SayariDatabase
) {
    private val prefs = context.getSharedPreferences("sayari_repo", Context.MODE_PRIVATE)

    suspend fun loadSongs(): List<Song> = withContext(Dispatchers.IO) {
        val raw = scanMediaStore()
        val entities = try {
            db.songDao().observeAll().firstOrNull() ?: emptyList()
        } catch (e: Exception) { emptyList() }
        val map = entities.associateBy { it.id }
        raw.map { s ->
            val e = map[s.id]
            s.copy(
                title = e?.customTitle ?: s.title,
                artist = e?.customArtist ?: s.artist
            )
        }
    }

    private fun scanMediaStore(): List<Song> {
        val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val cols = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.ALBUM
        )
        val out = mutableListOf<Song>()
        context.contentResolver.query(
            base, cols,
            "${MediaStore.Audio.Media.MIME_TYPE}=?",
            arrayOf("audio/mpeg"),
            MediaStore.Audio.Media.TITLE
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val uri = ContentUris.withAppendedId(base, id)
                out.add(Song(
                    id = id,
                    title = c.getString(1) ?: "بدون عنوان",
                    artist = c.getString(2) ?: "فنان غير معروف",
                    genre = "غير معروف",
                    uri = uri.toString(),
                    duration = c.getLong(3),
                    album = (c.getString(5) ?: "").takeUnless {
                        it == "<unknown>" || it.isBlank()
                    } ?: "ألبوم غير معروف",
                    added = c.getLong(4)
                ))
            }
        }
        return out
    }

    fun plays(id: Long): Int = prefs.getInt("p_$id", 0)

    fun recent(): List<Long> = prefs.getString("recent", "")
        ?.split(",")?.mapNotNull { it.toLongOrNull() } ?: emptyList()

    fun countPlay(id: Long) {
        val list = (listOf(id) + recent().filter { it != id }).take(30)
        prefs.edit()
            .putInt("p_$id", plays(id) + 1)
            .putString("recent", list.joinToString(","))
            .apply()
    }

    fun isFav(id: Long): Boolean = prefs.getBoolean("fav_$id", false)

    fun setFav(ids: List<Long>, on: Boolean) {
        val e = prefs.edit()
        ids.forEach { e.putBoolean("fav_$it", on) }
        e.apply()
    }

    suspend fun upsert(entity: SongEntity) {
        db.songDao().upsertAll(listOf(entity))
    }

    fun observeFav(): Flow<List<SongEntity>> = db.songDao().observeFav()
}
