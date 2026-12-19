package com.sayari.mohamed.musicplayer.ui.row

import android.view.View
import com.sayari.mohamed.musicplayer.data.model.Song

sealed class Row {
    abstract val id: String

    data class Section(val text: String) : Row() {
        override val id: String = "section:$text"
    }

    class Entry(
        val icon: String, val title: String, val info: String, val hue: Int,
        val click: () -> Unit, val hold: (() -> Unit)? = null
    ) : Row() {
        override val id: String = "entry:$title:$info"
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Entry) return false
            return title == other.title && info == other.info && hue == other.hue
        }
        override fun hashCode(): Int {
            var r = title.hashCode(); r = 31 * r + info.hashCode(); r = 31 * r + hue; return r
        }
    }

    data class Track(
        val song: Song, val list: List<Song>, val index: Int,
        val isPlaying: Boolean = false,
        val isSelected: Boolean = false,
        val isFav: Boolean = false
    ) : Row() {
        override val id: String = "track:${song.id}"
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Track) return false
            return song.id == other.song.id &&
                    isPlaying == other.isPlaying &&
                    isSelected == other.isSelected &&
                    isFav == other.isFav &&
                    song.title == other.song.title
        }
        override fun hashCode(): Int {
            var r = song.id.hashCode()
            r = 31 * r + isPlaying.hashCode()
            r = 31 * r + isSelected.hashCode()
            r = 31 * r + isFav.hashCode()
            return r
        }
    }

    class Custom(override val id: String, val build: () -> View) : Row() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Custom) return false
            return id == other.id
        }
        override fun hashCode(): Int = id.hashCode()
    }
}
