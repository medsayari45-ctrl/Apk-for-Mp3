package com.sayari.mohamed.musicplayer.ui.nowplaying

import androidx.lifecycle.ViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class NowPlayingUiState(
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val position: Long = 0L,
    val duration: Long = 0L,
    val shuffleMode: Boolean = false,
    val repeatMode: Int = 0,
    val isFav: Boolean = false,
    val speed: Float = 1f
)

@HiltViewModel
class NowPlayingViewModel @Inject constructor() : ViewModel() {
    private val _state = MutableStateFlow(NowPlayingUiState())
    val state: StateFlow<NowPlayingUiState> = _state.asStateFlow()
    private var controller: MediaController? = null

    fun bind(c: MediaController) {
        controller = c
        c.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { sync() }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { sync() }
            override fun onPlaybackStateChanged(playbackState: Int) { sync() }
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { sync() }
            override fun onRepeatModeChanged(repeatMode: Int) { sync() }
        })
        sync()
    }
    fun sync() {
        val c = controller ?: return
        _state.value = _state.value.copy(
            title = c.mediaMetadata.title?.toString() ?: "",
            artist = c.mediaMetadata.artist?.toString() ?: "",
            isPlaying = c.isPlaying,
            position = c.currentPosition,
            duration = c.duration.coerceAtLeast(0L),
            shuffleMode = c.shuffleModeEnabled,
            repeatMode = c.repeatMode,
            speed = c.playbackParameters.speed
        )
    }
    fun togglePlay() { controller?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun seekTo(pos: Long) { controller?.seekTo(pos) }
    fun next() { controller?.seekToNextMediaItem() }
    fun prev() { controller?.seekToPrevious() }
    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }
    fun toggleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }
    override fun onCleared() { super.onCleared(); controller = null }
}
