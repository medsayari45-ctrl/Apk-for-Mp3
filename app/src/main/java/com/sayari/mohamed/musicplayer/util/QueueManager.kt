package com.sayari.mohamed.musicplayer.util

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.sayari.mohamed.musicplayer.data.model.Song
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QueueManager @Inject constructor() {
    fun playNow(player: Player, items: List<Song>, index: Int) {
        player.setMediaItems(items.map { toMediaItem(it) }, index, 0L)
        player.prepare(); player.play()
    }
    fun playNext(player: Player, song: Song) {
        val cur = player.currentMediaItemIndex
        if (cur < 0) {
            player.setMediaItem(toMediaItem(song)); player.prepare(); player.play(); return
        }
        player.addMediaItem(cur + 1, toMediaItem(song))
    }
    fun addToQueue(player: Player, songs: List<Song>) {
        player.addMediaItems(songs.map { toMediaItem(it) })
    }
    fun removeAt(player: Player, index: Int) {
        if (index in 0 until player.mediaItemCount) player.removeMediaItem(index)
    }
    fun move(player: Player, from: Int, to: Int) {
        if (from in 0 until player.mediaItemCount && to in 0 until player.mediaItemCount)
            player.moveMediaItem(from, to)
    }
    fun clear(player: Player) { player.clearMediaItems() }
    private fun toMediaItem(s: Song): MediaItem =
        MediaItem.Builder().setMediaId(s.uri)
            .setMediaMetadata(MediaMetadata.Builder()
                .setTitle(s.title).setArtist(s.artist).build())
            .build()
}
