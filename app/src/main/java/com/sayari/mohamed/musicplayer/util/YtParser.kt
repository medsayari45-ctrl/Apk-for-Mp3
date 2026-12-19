package com.sayari.mohamed.musicplayer.util

/**
 * محلل روابط YouTube — صارم وآمن
 * يدعم: watch, youtu.be, shorts, embed, live, music.youtube.com, playlist
 * @author SAYARI Mohamed
 */
object YtParser {
    private val videoRx = Regex(
        """(?:youtu\.be/|(?:music\.)?youtube\.com/(?:watch\?(?:[^\s]*&)?v=|shorts/|embed/|live/))([A-Za-z0-9_-]{11})"""
    )
    private val listRx = Regex("""[?&]list=([A-Za-z0-9_-]{10,})""")

    /**
     * @return (isPlaylist, id) أو null إن لم يكن رابط YouTube صالح
     */
    fun parse(text: String): Pair<Boolean, String>? {
        val v = videoRx.find(text)
        if (v != null) return false to v.groupValues[1]
        val l = listRx.find(text)
        if (l != null && text.contains("youtube.com"))
            return true to l.groupValues[1]
        return null
    }
}
