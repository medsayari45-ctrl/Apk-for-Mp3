package com.sayari.mohamed.musicplayer.data.source

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.sayari.mohamed.musicplayer.data.model.Song

/**
 * قراءة سريعة للمكتبة (تستخدمها الخدمة لـ Android Auto)
 * @author SAYARI Mohamed
 */
object Library {
    fun songs(ctx: Context): List<Song> {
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
        try {
            ctx.contentResolver.query(
                base, cols,
                "${MediaStore.Audio.Media.MIME_TYPE}=?",
                arrayOf("audio/mpeg"), MediaStore.Audio.Media.TITLE
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val uri = ContentUris.withAppendedId(base, id).toString()
                    out.add(Song(
                        id = id,
                        title = c.getString(1) ?: "بدون عنوان",
                        artist = c.getString(2) ?: "فنان غير معروف",
                        genre = "",
                        uri = uri,
                        duration = c.getLong(3),
                        album = c.getString(5) ?: "",
                        added = c.getLong(4)
                    ))
                }
            }
        } catch (e: Exception) { }
        return out
    }
}
