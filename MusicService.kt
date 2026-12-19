package com.sayari.mohamed.musicplayer.player

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.extractor.metadata.vorbis.VorbisComment
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.sayari.mohamed.musicplayer.MainActivity
import com.sayari.mohamed.musicplayer.Store
import com.sayari.mohamed.musicplayer.data.model.Fx
import com.sayari.mohamed.musicplayer.data.model.Song
import com.sayari.mohamed.musicplayer.data.source.Library
import com.sayari.mohamed.musicplayer.player.widget.PlayerWidget
import com.sayari.mohamed.musicplayer.util.Tr
import kotlin.math.pow

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class MusicService : MediaLibraryService() {

    companion object {
        const val SLEEP = "sayari.sleep"
        const val FX = "sayari.fx"
    }

    private var session: MediaLibrarySession? = null
    private var exo: ExoPlayer? = null
    private lateinit var store: Store
    private val handler = Handler(Looper.getMainLooper())
    private val sleepStop = Runnable { session?.player?.pause() }

    private var eq: Equalizer? = null
    private var boost: BassBoost? = null
    private var fxSession = -1
    private var rgScale = 1f

    private val volumeTick = object : Runnable {
        override fun run() { updateVolume(); handler.postDelayed(this, 250) }
    }

    private fun updateVolume() {
        val p = exo ?: return
        var v = if (store.rgain) rgScale else 1f
        if (store.fade && p.isPlaying) {
            val dur = p.duration
            if (dur != C.TIME_UNSET && dur > 12_000L) {
                val pos = p.currentPosition
                val fin = (pos / 3000f).coerceIn(0f, 1f)
                val fout = ((dur - pos) / 3000f).coerceIn(0f, 1f)
                v *= minOf(fin, fout)
            }
        }
        val target = v.coerceIn(0f, 1f)
        if (p.volume != target) p.volume = target
    }

    private fun applyFx() {
        val p = exo ?: return
        val id = p.audioSessionId
        if (id == C.AUDIO_SESSION_ID_UNSET || id == 0) return
        try {
            if (id != fxSession) {
                eq?.release(); boost?.release()
                eq = Equalizer(0, id); boost = BassBoost(0, id); fxSession = id
            }
            val e = eq
            if (e != null) {
                val preset = store.eqPreset
                if (preset in Fx.presets.indices) {
                    e.setEnabled(true)
                    val curve = Fx.presets[preset].second
                    val bands = e.numberOfBands.toInt()
                    val range = e.bandLevelRange
                    for (b in 0 until bands) {
                        val idx = if (bands == 1) 0
                        else Math.round(b * (curve.size - 1f) / (bands - 1))
                        val mb = (curve[idx] * 100)
                            .coerceIn(range[0].toInt(), range[1].toInt())
                        e.setBandLevel(b.toShort(), mb.toShort())
                    }
                } else e.setEnabled(false)
            }
            val bs = store.bass
            val bb = boost
            if (bb != null && bb.strengthSupported) {
                bb.setStrength(bs.toShort())
                bb.setEnabled(bs > 0)
            }
        } catch (ex: Exception) { }
    }

    private fun parseDb(s: String): Float? =
        Regex("-?\\d+(\\.\\d+)?").find(s)?.value?.toFloatOrNull()

    private fun pushWidget(p: Player) {
        val md = p.mediaMetadata
        PlayerWidget.push(this, md.title?.toString() ?: "",
            md.artist?.toString() ?: "", p.isPlaying)
    }

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        Tr.lang = store.lang
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        exo = player
        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                android.widget.Toast.makeText(applicationContext,
                    "${error.errorCodeName}: ${error.cause?.message ?: ""}".take(200),
                    android.widget.Toast.LENGTH_LONG).show()
                if (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem(); player.prepare()
                }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) applyFx()
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { rgScale = 1f }
            override fun onMetadata(metadata: Metadata) {
                for (i in 0 until metadata.length()) {
                    val m = metadata.get(i)
                    var db: Float? = null
                    if (m is TextInformationFrame &&
                        m.description.equals("REPLAYGAIN_TRACK_GAIN", true)) {
                        db = m.values.firstOrNull()?.let { parseDb(it) }
                    } else if (m is VorbisComment &&
                        m.key.equals("REPLAYGAIN_TRACK_GAIN", true)) {
                        db = parseDb(m.value)
                    }
                    if (db != null) rgScale = 10f.pow(db / 20f).coerceAtMost(1f)
                }
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) { pushWidget(player) }
            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) { pushWidget(player) }
        })
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        session = MediaLibrarySession.Builder(this, player,
            object : MediaLibrarySession.Callback {
                override fun onConnect(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val commands = MediaSession.ConnectionResult
                        .DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
                        .add(SessionCommand(SLEEP, Bundle.EMPTY))
                        .add(SessionCommand(FX, Bundle.EMPTY)).build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(mediaSession)
                        .setAvailableSessionCommands(commands).build()
                }

                override fun onCustomCommand(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    when (customCommand.customAction) {
                        SLEEP -> {
                            handler.removeCallbacks(sleepStop)
                            val minutes = args.getInt("min", 0)
                            if (minutes > 0)
                                handler.postDelayed(sleepStop, minutes * 60_000L)
                        }
                        FX -> applyFx()
                    }
                    return Futures.immediateFuture(
                        SessionResult(SessionResult.RESULT_SUCCESS))
                }

                override fun onAddMediaItems(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    mediaItems: MutableList<MediaItem>
                ): ListenableFuture<MutableList<MediaItem>> {
                    val safe = mediaItems.mapNotNull { item ->
                        val id = item.mediaId
                        if (id.startsWith("content://media/") || id.startsWith("https://")) {
                            item.buildUpon().setUri(id).build()
                        } else null
                    }.toMutableList()
                    return Futures.immediateFuture(safe)
                }

                override fun onGetLibraryRoot(
                    session: MediaLibrarySession,
                    browser: MediaSession.ControllerInfo,
                    params: LibraryParams?
                ): ListenableFuture<LibraryResult<MediaItem>> =
                    Futures.immediateFuture(
                        LibraryResult.ofItem(folder("root", "SAYARI_MP3"), params))

                override fun onGetChildren(
                    session: MediaLibrarySession,
                    browser: MediaSession.ControllerInfo,
                    parentId: String, page: Int, pageSize: Int, params: LibraryParams?
                ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
                    val all = children(parentId)
                    val slice = if (pageSize in 1 until Int.MAX_VALUE)
                        all.drop(page * pageSize).take(pageSize) else all
                    return Futures.immediateFuture(
                        LibraryResult.ofItemList(ImmutableList.copyOf(slice), params))
                }

                override fun onGetItem(
                    session: MediaLibrarySession,
                    browser: MediaSession.ControllerInfo,
                    mediaId: String
                ): ListenableFuture<LibraryResult<MediaItem>> {
                    val s = Library.songs(this@MusicService)
                        .firstOrNull { it.uri == mediaId }
                    return Futures.immediateFuture(
                        if (s != null) LibraryResult.ofItem(songItem(s), null)
                        else LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE))
                }
            }).setSessionActivity(open).build()
        handler.post(volumeTick)
    }

    private fun folder(id: String, title: String) =
        MediaItem.Builder().setMediaId(id)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(Tr.t(title))
                .setIsBrowsable(true).setIsPlayable(false)
                .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED).build())
            .build()

    private fun songItem(s: Song) =
        MediaItem.Builder().setMediaId(s.uri)
            .setMediaMetadata(MediaMetadata.Builder()
                .setTitle(s.title).setArtist(s.artist)
                .setIsBrowsable(false).setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC).build())
            .build()

    private fun children(parent: String): List<MediaItem> {
        if (parent == "root") return listOf(
            folder("all", "كل الأغاني"),
            folder("fav", "المفضلة"),
            folder("top", "الأكثر استماعًا"),
            folder("recent", "أُضيفت حديثًا")
        )
        val st = Store(this)
        val all = Library.songs(this)
        val list = when (parent) {
            "all" -> all
            "fav" -> all.filter { st.isFav(it.id) }
            "top" -> all.filter { st.plays(it.id) > 0 }
                .sortedByDescending { st.plays(it.id) }.take(100)
            "recent" -> all.sortedByDescending { it.added }.take(100)
            else -> emptyList()
        }
        return list.map { songItem(it) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player ?: return
        if (!p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(sleepStop)
        handler.removeCallbacks(volumeTick)
        try { eq?.release() } catch (e: Exception) {}
        try { boost?.release() } catch (e: Exception) {}
        eq = null; boost = null
        session?.let { s ->
            try { s.release() } catch (e: Exception) {}
            try { s.player.release() } catch (e: Exception) {}
        }
        session = null
        exo = null
        super.onDestroy()
    }
}
