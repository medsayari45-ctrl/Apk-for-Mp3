package com.sayari.mohamed.musicplayer

import android.Manifest
import android.animation.ArgbEvaluator
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.GestureDetector
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.sayari.mohamed.musicplayer.data.local.prefs.SettingsDataStore
import com.sayari.mohamed.musicplayer.data.model.DurationClass
import com.sayari.mohamed.musicplayer.data.model.Fx
import com.sayari.mohamed.musicplayer.data.model.Song
import com.sayari.mohamed.musicplayer.data.model.YtLink
import com.sayari.mohamed.musicplayer.player.MusicService
import com.sayari.mohamed.musicplayer.ui.common.EqView
import com.sayari.mohamed.musicplayer.ui.common.pop
import com.sayari.mohamed.musicplayer.ui.common.pressable
import com.sayari.mohamed.musicplayer.util.Lyrics
import com.sayari.mohamed.musicplayer.util.Tr
import com.sayari.mohamed.musicplayer.util.TV
import com.sayari.mohamed.musicplayer.util.YtParser
import com.sayari.mohamed.musicplayer.youtube.YoutubeAudioExtractor
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import javax.inject.Inject
import kotlin.concurrent.thread
import kotlin.math.abs

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var settingsDataStore: SettingsDataStore

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private enum class Tab(val label: String, val icon: String) {
        HOME("Home", "🏠"), EXPLORE("Explore", "🧭"), LIBRARY("Library", "📚"),
        PLAYLISTS("Playlists", "🎵"), SETTINGS("Settings", "⚙️")
    }

    private sealed class Detail {
        object All : Detail()
        object Fav : Detail()
        data class Folder(val name: String) : Detail()
        data class Dur(val cls: DurationClass) : Detail()
        data class Artist(val name: String) : Detail()
        data class Playlist(val name: String) : Detail()
        object Yt : Detail()
        data class Album(val name: String) : Detail()
        object Hidden : Detail()
        data class Smart(val kind: Int) : Detail()
    }

    private enum class Sort(val label: String) {
        DEFAULT("الافتراضي"), TITLE("العنوان"), ARTIST("الفنان"),
        ADDED("الأحدث"), PLAYS("الأكثر تشغيلًا"), LENGTH("المدة")
    }

    private sealed class Row {
        class Section(val text: String) : Row()
        class Entry(
            val icon: String, val title: String, val info: String, val hue: Int,
            val click: () -> Unit, val hold: (() -> Unit)? = null
        ) : Row()
        class Track(val song: Song, val list: List<Song>, val index: Int) : Row()
        class Custom(val build: () -> View) : Row()
    }

    private lateinit var store: Store
    private var songs = listOf<Song>()
    private var byId = mapOf<Long, Song>()
    private var byUri = mapOf<String, Song>()
    private var tab = Tab.HOME
    private var detail: Detail? = null
    private var durFilter: DurationClass? = null
    private var query = ""
    private val selected = linkedSetOf<Long>()
    private var selecting = false
    private var lastToggled = -1L
    private var shownSongs = listOf<Song>()
    private var rows = listOf<Row>()
    private val entered = hashSetOf<Int>()
    private var titleText = ""
    private var subText = ""

    private var player: MediaController? = null
    private lateinit var future: ListenableFuture<MediaController>
    private var dragging = false
    private var lastId: String? = null
    private var lastPlaying: Boolean? = null
    private var nowOpen = false
    private var barSelecting = false
    private var sort = Sort.DEFAULT
    private var restored = false
    private lateinit var nowQueue: TextView
    private lateinit var nowSpeed: TextView
    private lateinit var nowLyrics: TextView
    private lateinit var selHideV: View
    private lateinit var selUnhideV: View
    private lateinit var lyricsView: LinearLayout
    private lateinit var lyricsBox: LinearLayout
    private lateinit var lyricsScroll: ScrollView
    private lateinit var lyricsTitle: TextView
    private var lyricLines = listOf<Lyrics.Line>()
    private var lyricViews = listOf<TextView>()
    private var lyricIdx = -1
    private var lyricsOpen = false
    private var rawSongs = listOf<Song>()
    private var allSongs = listOf<Song>()

    private lateinit var header: TextView
    private lateinit var sub: TextView
    private lateinit var back: TextView
    private lateinit var selAll: TextView
    private lateinit var search: EditText
    private lateinit var actions: LinearLayout
    private lateinit var lv: ListView
    private lateinit var mini: LinearLayout
    private lateinit var miniEq: EqView
    private lateinit var miniArt: ImageView
    private lateinit var miniTitle: TextView
    private lateinit var miniArtist: TextView
    private lateinit var miniPlay: ImageView
    private lateinit var miniProg: ProgressBar
    private lateinit var nav: LinearLayout
    private lateinit var selBar: LinearLayout
    private lateinit var selRemove: View
    private lateinit var nowView: LinearLayout
    private lateinit var disc: FrameLayout
    private lateinit var discHole: View
    private lateinit var discNote: TextView
    private lateinit var nowTitle: TextView
    private lateinit var nowArtist: TextView
    private lateinit var nowFav: TextView
    private lateinit var nowSeek: SeekBar
    private lateinit var nowTime: TextView
    private lateinit var nowPlay: ImageView
    private lateinit var nowShuffle: TextView
    private lateinit var nowRepeat: TextView
    private val navIcons = mutableMapOf<Tab, TextView>()
    private val navLabels = mutableMapOf<Tab, TextView>()

    private val bg = Color.parseColor("#0F0F17")
    private val card = Color.parseColor("#1C1C29")
    private val accent = Color.parseColor("#8B5CF6")
    private val muted = Color.parseColor("#9A9AB0")
    private val pink = Color.parseColor("#EC4899")
    private val gold = Color.parseColor("#F5C26B")
    private val violetDeep = Color.parseColor("#6D4AE0")
    private val navDots = mutableMapOf<Tab, View>()
    private val selFill = Color.parseColor("#2A2145")
    private val handler = Handler(Looper.getMainLooper())
    private val audioPerm = if (Build.VERSION.SDK_INT >= 33)
        Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

    private val spin by lazy {
        ObjectAnimator.ofFloat(disc, View.ROTATION, 0f, 360f).apply {
            duration = 14000
            interpolator = LinearInterpolator()
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { discNote.rotation = -disc.rotation }
        }
    }

    private val tick = object : Runnable {
        override fun run() { sync(); handler.postDelayed(this, 1000) }
    }

    private fun clock(ms: Long) =
        String.format(Locale.US, "%d:%02d", ms / 60000, ms / 1000 % 60)

    private fun hm(ms: Long): String {
        val m = ms / 60000
        return if (m >= 60) "${m / 60} س ${m % 60} د" else "$m د"
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun box(c: Int, radius: Int = 16) = GradientDrawable().apply {
        setColor(c); cornerRadius = dp(radius).toFloat()
    }

    private fun outline(c: Int, stroke: Int, radius: Int = 16) = box(c, radius).apply {
        setStroke(dp(2), stroke)
    }

    private fun oval(c: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL; setColor(c)
    }

    private fun hueOf(seed: String) = (seed.hashCode() and 0x7fffffff) % 360

    private fun hsv(h: Int, s: Float = 0.55f, v: Float = 0.6f) =
        Color.HSVToColor(floatArrayOf(((h % 360) + 360) % 360f, s, v))

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun row() = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)
    private fun tr(s: String) = Tr.t(s)
    private fun toast(s: String) = Toast.makeText(this, tr(s), Toast.LENGTH_SHORT).show()

    private val dirFlag
        get() = if (Tr.lang == "ar") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR

    private fun label(points: Float, c: Int = Color.WHITE) = TV(this).apply {
        textSize = points; setTextColor(c); maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        textDirection = View.TEXT_DIRECTION_FIRST_STRONG
    }

    private fun centered(t: TextView) = t.apply {
        textAlignment = View.TEXT_ALIGNMENT_CENTER; gravity = Gravity.CENTER
    }

    private fun bold(t: TextView) = t.apply {
        setTypeface(typeface, Typeface.BOLD)
    }

    private fun gradOval() = GradientDrawable(
        GradientDrawable.Orientation.TL_BR, intArrayOf(accent, violetDeep, pink)
    ).apply { shape = GradientDrawable.OVAL }

    private fun iconBtn(res: Int, side: Int, c: Int, action: () -> Unit) = ImageView(this).apply {
        setImageResource(res); background = box(c, side / 2)
        val pad = dp(side / 4); setPadding(pad, pad, pad, pad)
        setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); action()
        }
        pressable(0.88f)
    }

    private fun currentSong(): Song? = byUri[player?.currentMediaItem?.mediaId ?: ""]
    private fun genreOf(s: Song) = store.folderOf(s.id) ?: s.genre
    private fun granted() = checkSelfPermission(audioPerm) == PackageManager.PERMISSION_GRANTED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        Tr.lang = store.lang
        YoutubeAudioExtractor.init(this)

        tab = Tab.values().getOrElse(savedInstanceState?.getInt("tab") ?: 0) { Tab.HOME }
        savedInstanceState?.getString("folder")?.let { detail = Detail.Folder(it) }
        window.statusBarColor = bg
        window.navigationBarColor = bg

        header = bold(label(24f))
        sub = label(13f, muted)
        back = label(26f).apply {
            text = "→"
            setPaddingRelative(0, dp(8), dp(14), dp(8))
            contentDescription = Tr.t("رجوع")
            setOnClickListener { goBack() }
        }
        selAll = label(14f, accent).apply {
            text = "تحديد الكل"
            setPaddingRelative(dp(12), dp(8), 0, dp(8))
            visibility = View.GONE
            setOnClickListener { selectAll() }
        }
        bold(selAll)
        val titles = column().apply { addView(header); addView(sub) }
        val top = row().apply {
            addView(back); addView(titles, lp(0, -2, 1f)); addView(selAll)
        }

        search = EditText(this).apply {
            hint = tr("ابحث عن أغنية أو فنان")
            setSingleLine(); textSize = 15f
            setTextColor(Color.WHITE); setHintTextColor(muted)
            background = box(card, 24)
            setPadding(dp(18), dp(12), dp(18), dp(12))
            contentDescription = Tr.t("ابحث")
        }
        actions = row()
        lv = ListView(this).apply {
            divider = null; isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            setSelector(android.R.color.transparent)
            adapter = rowsAdapter
        }

        miniEq = EqView(this, Color.WHITE).apply { active = false }
        miniArt = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, o: Outline) {
                    o.setRoundRect(0, 0, v.width, v.height, dp(16).toFloat())
                }
            }
            contentDescription = Tr.t("غلاف الأغنية")
        }
        val miniTile = FrameLayout(this).apply {
            background = gradOval().apply {
                shape = GradientDrawable.RECTANGLE; cornerRadius = dp(16).toFloat()
            }
            addView(miniArt, FrameLayout.LayoutParams(-1, -1))
            addView(miniEq, FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER))
        }
        miniTitle = bold(label(16f))
        miniArtist = label(13f, muted)
        val miniTexts = column().apply {
            setPadding(dp(12), 0, dp(8), 0); addView(miniTitle); addView(miniArtist)
        }
        miniPlay = iconBtn(R.drawable.play, 52, accent) { togglePlay() }
        miniPlay.background = gradOval()
        miniPlay.contentDescription = Tr.t("تشغيل/إيقاف")
        val miniNext = iconBtn(R.drawable.next, 52, Color.TRANSPARENT) {
            player?.seekToNextMediaItem()
        }
        miniNext.contentDescription = Tr.t("التالي")
        miniProg = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            progressTintList = ColorStateList.valueOf(gold)
            progressBackgroundTintList = ColorStateList.valueOf(Color.parseColor("#33FFFFFF"))
            max = 1; progress = 0
        }
        val miniRow = row().apply {
            addView(miniTile, lp(dp(54), dp(54)))
            addView(miniTexts, lp(0, -2, 1f))
            addView(miniPlay, lp(dp(52), dp(52)).apply { marginEnd = dp(4) })
            addView(miniNext, lp(dp(52), dp(52)))
        }
        mini = column().apply {
            background = box(card, 24).apply {
                setStroke(dp(1), Color.parseColor("#33F5C26B"))
            }
            setPadding(dp(12), dp(10), dp(12), dp(8))
            visibility = View.GONE
            elevation = dp(8).toFloat()
            addView(miniRow)
            addView(miniProg, lp(-1, dp(4)).apply { topMargin = dp(8) })
            isClickable = true
            setOnClickListener { openNow() }
            pressable(0.98f)
        }

        nav = row().apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            background = box(card, 28)
            setPadding(dp(6), dp(4), dp(6), dp(4))
            elevation = dp(6).toFloat()
        }
        Tab.values().forEach { t ->
            val ic = centered(label(26f)).apply { text = t.icon }
            val tx = centered(label(12f, muted)).apply { text = tabName(t) }
            val dot = View(this).apply {
                background = oval(gold); alpha = 0f; scaleX = 0f; scaleY = 0f
            }
            navIcons[t] = ic; navLabels[t] = tx; navDots[t] = dot
            val item = column().apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(6))
                minimumHeight = dp(48)
                contentDescription = Tr.t(tabName(t))
                addView(ic, lp(-2, -2))
                addView(tx, lp(-2, -2))
                addView(dot, lp(dp(6), dp(6)).apply { topMargin = dp(3) })
                isClickable = true
                setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    switchTab(t)
                }
                pressable(0.9f)
            }
            nav.addView(item, lp(0, -2, 1f))
        }

        selBar = row().apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            background = box(selFill, 24)
            setPadding(dp(6), dp(6), dp(6), dp(6))
            visibility = View.GONE
        }
        fun act(icon: String, name: String, click: () -> Unit): View {
            val item = column().apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(4), 0, dp(4))
                minimumHeight = dp(48)
                contentDescription = Tr.t(name)
                addView(centered(label(20f)).apply { text = icon }, lp(-2, -2))
                addView(centered(label(10f, Color.WHITE)).apply { text = name }, lp(-2, -2))
                isClickable = true
                setOnClickListener { click() }
                pressable(0.9f)
            }
            selBar.addView(item, lp(0, -2, 1f))
            return item
        }
        act("▶", "تشغيل") { selPlay() }
        act("♥", "مفضلة") { selFav() }
        act("＋", "قائمة") { selToPlaylist() }
        act("📁", "نقل") { selMove() }
        selRemove = act("🗑", "إزالة") { selRemoveFromList() }
        selHideV = act("🙈", "إخفاء") { selHide(true) }
        selUnhideV = act("👁", "إظهار") { selHide(false) }
        val bottom = FrameLayout(this).apply {
            addView(nav, FrameLayout.LayoutParams(-1, -2))
            addView(selBar, FrameLayout.LayoutParams(-1, -2))
        }

        val main = column().apply {
            setPadding(dp(16), dp(16), dp(16), dp(12))
            addView(top)
            addView(search, lp(-1, -2).apply { topMargin = dp(14) })
            addView(actions, lp(-1, -2).apply { topMargin = dp(10) })
            addView(lv, lp(-1, 0, 1f).apply { topMargin = dp(8) })
            addView(mini, lp(-1, -2).apply { topMargin = dp(8) })
            addView(bottom, lp(-1, -2).apply { topMargin = dp(8) })
        }

        buildNowPlaying()
        buildLyrics()

        val root = FrameLayout(this).apply {
            layoutDirection = dirFlag
            isFocusableInTouchMode = true
            setBackgroundColor(bg)
            addView(main, FrameLayout.LayoutParams(-1, -1))
            addView(nowView, FrameLayout.LayoutParams(-1, -1))
            addView(lyricsView, FrameLayout.LayoutParams(-1, -1))
        }
        setContentView(root)

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) { query = s.toString().trim(); render() }
        })
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { goBack() }
        })

        val token = SessionToken(this, ComponentName(this, MusicService::class.java))
        future = MediaController.Builder(this, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                player = c
                c.setPlaybackSpeed(store.speed)
                c.addListener(object : Player.Listener {
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                            mediaItem?.mediaId?.let { u ->
                                byUri[u]?.let { store.countPlay(it.id) }
                            }
                        }
                        sync()
                    }
                    override fun onIsPlayingChanged(isPlaying: Boolean) { sync() }
                    override fun onPlaybackStateChanged(playbackState: Int) { sync() }
                    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { sync() }
                    override fun onRepeatModeChanged(repeatMode: Int) { sync() }
                })
                restoreQueue()
                sync()
                rowsAdapter.notifyDataSetChanged()
            } catch (e: Exception) { }
        }, ContextCompat.getMainExecutor(this))

        updateNav(false)
        render()
        if (savedInstanceState == null) handleShared(intent)
        if (!granted()) requestPermissions(
            if (Build.VERSION.SDK_INT >= 33)
                arrayOf(audioPerm, Manifest.permission.POST_NOTIFICATIONS)
            else arrayOf(audioPerm), 1
        )
    }

    override fun onStart() {
        super.onStart()
        if (granted()) load()
        handler.removeCallbacks(tick)
        tick.run()
        if (player?.isPlaying == true) startNote()
    }

    override fun onStop() {
        saveQueue()
        handler.removeCallbacks(tick)
        stopNote()
        super.onStop()
    }

    override fun onDestroy() {
        try { if (breathe.isStarted) breathe.cancel() } catch (e: Exception) { }
        try { if (spin.isStarted) spin.cancel() } catch (e: Exception) { }
        try { themeAnim?.cancel() } catch (e: Exception) { }
        handler.removeCallbacksAndMessages(null)
        MediaController.releaseFuture(future)
        scope.cancel()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("tab", tab.ordinal)
        outState.putString("folder", (detail as? Detail.Folder)?.name)
        super.onSaveInstanceState(outState)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (granted()) load() else render()
    }

    private fun buildNowPlaying() {
        val small = resources.displayMetrics.heightPixels /
                resources.displayMetrics.density < 700
        val discSize = if (small) 200 else 270
        val closeBtn = label(34f).apply {
            text = "▾"
            setPaddingRelative(dp(8), dp(4), dp(20), dp(4))
            contentDescription = Tr.t("إغلاق")
            setOnClickListener { closeNow() }
        }
        val nowTop = row().apply {
            addView(closeBtn)
            addView(centered(label(14f, muted)).apply { text = "قيد التشغيل" }, lp(0, -2, 1f))
            addView(View(this@MainActivity), lp(dp(40), 1))
        }
        disc = FrameLayout(this).apply {
            background = discDrawable(200)
            contentDescription = Tr.t("قرص الأغنية")
            discHole = View(this@MainActivity).apply { background = oval(bg) }
            discNote = centered(label(if (small) 10f else 12f, Color.WHITE)).apply {
                text = "Med& Noor"; alpha = 0.28f; ellipsize = null
                typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
                letterSpacing = 0.1f
            }
            addView(discHole, FrameLayout.LayoutParams(
                dp(discSize / 3), dp(discSize / 3), Gravity.CENTER))
            addView(discNote, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        }
        nowTitle = centered(bold(label(24f)))
        nowArtist = centered(label(16f, muted))
        nowFav = centered(label(36f, muted)).apply {
            text = "♡"
            setPadding(dp(10), dp(4), dp(10), dp(4))
            contentDescription = Tr.t("مفضلة")
            setOnClickListener { v ->
                currentSong()?.let { s ->
                    store.toggleFav(s.id); v.pop(); sync(); render(false)
                }
            }
        }
        nowSeek = SeekBar(this).apply {
            progressTintList = ColorStateList.valueOf(accent)
            thumbTintList = ColorStateList.valueOf(gold)
            setPadding(dp(12), dp(18), dp(12), dp(8))
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            contentDescription = Tr.t("شريط التقدم")
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, p: Int, user: Boolean) {
                    if (user) nowTime.text = "${clock(p.toLong())} / ${clock(s.max.toLong())}"
                }
                override fun onStartTrackingTouch(s: SeekBar) { dragging = true }
                override fun onStopTrackingTouch(s: SeekBar) {
                    player?.seekTo(s.progress.toLong()); dragging = false
                }
            })
        }
        nowTime = centered(label(12f, muted)).apply {
            textDirection = View.TEXT_DIRECTION_LTR
        }
        nowShuffle = centered(label(28f)).apply {
            text = "🔀"; alpha = 0.4f
            setPadding(dp(16), dp(12), dp(16), dp(12))
            contentDescription = Tr.t("عشوائي")
            setOnClickListener { v ->
                player?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }; v.pop()
            }
        }
        nowRepeat = centered(label(28f)).apply {
            text = "🔁"; alpha = 0.4f
            setPadding(dp(16), dp(12), dp(16), dp(12))
            contentDescription = Tr.t("تكرار")
            setOnClickListener { v ->
                player?.let {
                    it.repeatMode = when (it.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                }
                v.pop()
            }
        }
        nowPlay = iconBtn(R.drawable.play, 92, accent) { togglePlay() }
        nowPlay.background = gradOval()
        nowPlay.elevation = dp(10).toFloat()
        nowPlay.contentDescription = Tr.t("تشغيل/إيقاف")
        val prev = iconBtn(R.drawable.prev, 68, Color.TRANSPARENT) { player?.seekToPrevious() }
        prev.contentDescription = Tr.t("السابق")
        val next = iconBtn(R.drawable.next, 68, Color.TRANSPARENT) { player?.seekToNextMediaItem() }
        next.contentDescription = Tr.t("التالي")
        val controls = row().apply {
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            addView(nowShuffle)
            addView(prev, lp(dp(68), dp(68)))
            addView(nowPlay, lp(dp(92), dp(92)).apply { setMargins(dp(6), 0, dp(6), 0) })
            addView(next, lp(dp(68), dp(68)))
            addView(nowRepeat)
        }
        nowQueue = label(32f, muted).apply {
            text = "☰"
            setPadding(dp(10), dp(4), dp(10), dp(4))
            contentDescription = Tr.t("قائمة الانتظار")
            setOnClickListener { v -> v.pop(); showQueue() }
        }
        nowLyrics = label(30f, muted).apply {
            text = "📝"
            setPadding(dp(10), dp(4), dp(10), dp(4))
            contentDescription = Tr.t("الكلمات")
            setOnClickListener { v -> v.pop(); openLyrics() }
        }
        nowSpeed = bold(label(18f, muted)).apply {
            text = "1x"
            setPadding(dp(10), dp(4), dp(10), dp(4))
            contentDescription = Tr.t("سرعة التشغيل")
            setOnClickListener { v -> v.pop(); speedDialog() }
        }
        val favRow = row().apply {
            gravity = Gravity.CENTER
            addView(nowFav, lp(-2, -2).apply { marginEnd = dp(14) })
            addView(nowLyrics, lp(-2, -2).apply { marginEnd = dp(14) })
            addView(nowSpeed, lp(-2, -2).apply { marginEnd = dp(14) })
            addView(nowQueue)
        }
        nowView = object : LinearLayout(this@MainActivity) {
            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                if (ev.actionMasked == MotionEvent.ACTION_DOWN)
                    swipeOk = !(ev.y >= nowSeek.top - dp(20) &&
                            ev.y <= nowSeek.bottom + dp(20))
                if (swipeOk) swipe.onTouchEvent(ev)
                return super.dispatchTouchEvent(ev)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = dirFlag
            setBackgroundColor(bg)
            visibility = View.GONE
            isClickable = true
            setPadding(dp(24), dp(20), dp(24), dp(20))
            addView(nowTop)
            addView(disc, lp(dp(discSize), dp(discSize)).apply {
                topMargin = dp(if (small) 12 else 28)
                gravity = Gravity.CENTER_HORIZONTAL
            })
            addView(nowTitle, lp(-1, -2).apply { topMargin = dp(24) })
            addView(nowArtist, lp(-1, -2).apply { topMargin = dp(4) })
            addView(favRow, lp(-1, -2).apply { topMargin = dp(8) })
            addView(nowSeek, lp(-1, -2).apply { topMargin = dp(4) })
            addView(nowTime)
            addView(controls, lp(-1, -2).apply { topMargin = dp(12) })
        }
    }

    private fun discDrawable(h: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        gradientType = GradientDrawable.SWEEP_GRADIENT
        colors = intArrayOf(
            hsv(h, 0.65f, 0.85f), hsv(h + 60, 0.65f, 0.45f),
            hsv(h + 120, 0.6f, 0.8f), hsv(h, 0.65f, 0.85f)
        )
    }

    private fun openNow() {
        if ((player?.mediaItemCount ?: 0) == 0 || nowOpen) return
        nowOpen = true
        nowView.translationY = resources.displayMetrics.heightPixels.toFloat()
        nowView.visibility = View.VISIBLE
        nowView.animate().translationY(0f).setDuration(420)
            .setInterpolator(DecelerateInterpolator(2f)).start()
    }

    private fun closeNow() {
        if (!nowOpen) return
        nowOpen = false
        nowView.animate().translationY(resources.displayMetrics.heightPixels.toFloat())
            .setDuration(300).setInterpolator(AccelerateInterpolator())
            .withEndAction { if (!nowOpen) nowView.visibility = View.GONE }.start()
    }

    private val breathe by lazy {
        android.animation.AnimatorSet().apply {
            val x = ObjectAnimator.ofFloat(disc, View.SCALE_X, 1f, 1.04f).apply {
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
            }
            val y = ObjectAnimator.ofFloat(disc, View.SCALE_Y, 1f, 1.04f).apply {
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
            }
            playTogether(x, y); duration = 1600
        }
    }

    private fun spinDisc(playing: Boolean) {
        if (playing) startNote() else stopNote()
        if (playing) {
            if (!breathe.isStarted) breathe.start()
            else if (breathe.isPaused) breathe.resume()
        } else if (breathe.isRunning) breathe.pause()
        if (playing) {
            if (!spin.isStarted) spin.start()
            else if (spin.isPaused) spin.resume()
        } else if (spin.isRunning) spin.pause()
    }

    private fun togglePlay() {
        player?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    private fun sync() {
        val p = player ?: return
        val has = p.mediaItemCount > 0
        if (has && mini.visibility != View.VISIBLE) {
            mini.visibility = View.VISIBLE
            mini.translationY = dp(90).toFloat()
            mini.animate().translationY(0f).setDuration(420)
                .setInterpolator(OvershootInterpolator(1.2f)).start()
        } else if (!has && mini.visibility != View.GONE) {
            mini.visibility = View.GONE
            if (nowOpen) closeNow()
        }
        val md = p.mediaMetadata
        val title = md.title?.toString() ?: ""
        val art = md.artist?.toString() ?: ""
        miniTitle.text = title; miniArtist.text = art
        nowTitle.text = title; nowArtist.text = art
        val total = p.duration.coerceAtLeast(0L)
        val pos = p.currentPosition.coerceAtLeast(0L)
        miniProg.max = total.toInt().coerceAtLeast(1)
        miniProg.progress = pos.toInt()
        if (!dragging) {
            nowSeek.max = total.toInt()
            nowSeek.progress = pos.toInt()
            nowTime.text = "${clock(pos)} / ${clock(total)}"
        }

        val playing = p.isPlaying
        miniEq.active = playing
        var needRefresh = false
        if (playing != lastPlaying) {
            val first = lastPlaying == null
            lastPlaying = playing
            val res = if (playing) R.drawable.pause else R.drawable.play
            miniPlay.setImageResource(res)
            nowPlay.setImageResource(res)
            disc.elevation = if (playing) dp(14).toFloat() else dp(4).toFloat()
            if (!first) { miniPlay.pop(); nowPlay.pop() }
            spinDisc(playing)
            needRefresh = true
        }
        val id = p.currentMediaItem?.mediaId
        if (id != lastId) {
            lastId = id
            disc.background = discDrawable(hueOf(title))
            refreshArt()
            if (noteRunning) {
                handler.removeCallbacks(noteStep); notePhase = 0
                handler.post(noteStep)
            }
            if (lyricsOpen) loadLyrics()
            needRefresh = true
        }
        if (needRefresh) rowsAdapter.notifyDataSetChanged()

        nowShuffle.alpha = if (p.shuffleModeEnabled) 1f else 0.4f
        nowRepeat.text = if (p.repeatMode == Player.REPEAT_MODE_ONE) "🔂" else "🔁"
        nowRepeat.alpha = if (p.repeatMode == Player.REPEAT_MODE_OFF) 0.4f else 1f
        val fav = currentSong()?.let { store.isFav(it.id) } == true
        nowFav.text = if (fav) "♥" else "♡"
        nowFav.setTextColor(if (fav) pink else muted)
        nowSpeed.text = fmtSpeed(p.playbackParameters.speed) + "x"
        nowSpeed.setTextColor(if (p.playbackParameters.speed != 1f) gold else muted)
        if (lyricsOpen) updateLyrics(pos)
    }

    private fun goBack() {
        when {
            lyricsOpen -> closeLyrics()
            nowOpen -> closeNow()
            selecting -> clearSelection()
            query.isNotEmpty() -> search.setText("")
            detail != null -> { detail = null; durFilter = null; render() }
            tab != Tab.HOME -> switchTab(Tab.HOME)
            else -> finish()
        }
    }

    private fun switchTab(t: Tab) {
        val same = t == tab && detail == null && query.isEmpty()
        tab = t; detail = null; durFilter = null
        selected.clear(); selecting = false
        updateNav(true)
        if (same) { lv.smoothScrollToPosition(0); return }
        if (search.text.isNotEmpty()) search.setText("") else { render(); chrome() }
    }

    private fun updateNav(animate: Boolean) {
        Tab.values().forEach { t ->
            val on = t == tab
            val ic = navIcons[t] ?: return@forEach
            val tx = navLabels[t] ?: return@forEach
            tx.setTextColor(if (on) Color.WHITE else muted)
            tx.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
            val s = if (on) 1.2f else 1f
            val a = if (on) 1f else 0.5f
            val dot = navDots[t]
            val da = if (on) 1f else 0f
            if (animate) dot?.animate()?.alpha(da)?.scaleX(da)?.scaleY(da)
                ?.setDuration(300)?.setInterpolator(OvershootInterpolator(3f))?.start()
            else { dot?.alpha = da; dot?.scaleX = da; dot?.scaleY = da }
            if (animate) {
                ic.animate().scaleX(s).scaleY(s).alpha(a).setDuration(220).start()
                if (on) ic.pop()
            } else { ic.scaleX = s; ic.scaleY = s; ic.alpha = a }
        }
    }

    private fun open(d: Detail) { detail = d; durFilter = null; render() }

    private fun toggle(s: Song) {
        lastToggled = s.id
        if (!selected.add(s.id)) selected.remove(s.id)
        selecting = selected.isNotEmpty()
        afterSelection()
    }

    private fun startSelect(s: Song) {
        lastToggled = s.id; selecting = true; selected.add(s.id); afterSelection()
    }

    private fun selectAll() {
        val ids = shownSongs.map { it.id }
        if (selected.containsAll(ids)) selected.clear() else selected.addAll(ids)
        lastToggled = -1L
        selecting = selected.isNotEmpty()
        afterSelection()
    }

    private fun clearSelection() {
        selected.clear(); selecting = false; lastToggled = -1L; afterSelection()
    }

    private fun afterSelection() {
        rowsAdapter.notifyDataSetChanged(); chrome()
    }

    private fun picked() = allSongs.filter { it.id in selected }

    private fun selPlay() {
        val l = picked(); if (l.isEmpty()) return
        play(l, 0, false); clearSelection()
    }

    private fun selFav() {
        val l = picked(); if (l.isEmpty()) return
        val allFav = l.all { store.isFav(it.id) }
        store.setFav(l.map { it.id }, !allFav)
        toast(if (allFav) "أُزيلت من المفضلة" else "أُضيفت ${l.size} إلى المفضلة")
        clearSelection(); render(false)
    }

    private fun selToPlaylist() {
        val ids = picked().map { it.id }; if (ids.isEmpty()) return
        pickPlaylist { name ->
            store.addToPlaylist(name, ids)
            toast("أُضيفت ${ids.size} إلى «$name»")
            clearSelection(); render(false)
        }
    }

    private fun selMove() {
        val ids = picked().map { it.id }; if (ids.isEmpty()) return
        pickFolder { f -> moveSongs(ids, f) }
    }

    private fun selRemoveFromList() {
        val ids = picked().map { it.id }; if (ids.isEmpty()) return
        when (val d = detail) {
            is Detail.Playlist -> store.removeFromPlaylist(d.name, ids)
            is Detail.Fav -> store.setFav(ids, false)
            else -> {}
        }
        clearSelection(); render(false)
    }

    private fun choose(title: String, items: List<Pair<String, () -> Unit>>) {
        AlertDialog.Builder(this).setTitle(tr(title))
            .setItems(items.map { tr(it.first) }.toTypedArray()) { _, i ->
                items[i].second()
            }.show()
    }

    private fun ask(title: String, ok: String, prefill: String = "", done: (String) -> Unit) {
        val input = EditText(this).apply { setSingleLine(); setText(prefill) }
        val frame = FrameLayout(this).apply {
            setPadding(dp(20), dp(8), dp(20), 0); addView(input)
        }
        AlertDialog.Builder(this).setTitle(tr(title)).setView(frame)
            .setPositiveButton(tr(ok)) { _, _ ->
                val n = input.text.toString().trim()
                if (n.isNotEmpty()) done(n)
            }.setNegativeButton(tr("إلغاء"), null).show()
    }

    private fun confirm(title: String, ok: String, done: () -> Unit) {
        AlertDialog.Builder(this).setTitle(tr(title))
            .setPositiveButton(tr(ok)) { _, _ -> done() }
            .setNegativeButton(tr("إلغاء"), null).show()
    }

    private fun folderNames(): List<String> =
        (songs.map { genreOf(it) } + store.customFolders()).distinct().sorted()

    private fun pickFolder(onPick: (String) -> Unit) {
        val items = mutableListOf<Pair<String, () -> Unit>>()
        folderNames().forEach { n -> items.add("📁  $n" to { onPick(n) }) }
        items.add("➕  مجلد جديد" to {
            ask("مجلد جديد", "إنشاء") { n -> store.addFolder(n); onPick(n) }
        })
        choose("نقل إلى", items)
    }

    private fun pickPlaylist(onPick: (String) -> Unit) {
        val items = mutableListOf<Pair<String, () -> Unit>>()
        store.playlistNames().forEach { n -> items.add("🎶  $n" to { onPick(n) }) }
        items.add("➕  قائمة جديدة" to {
            ask("قائمة جديدة", "إنشاء") { n -> store.createPlaylist(n); onPick(n) }
        })
        choose("إضافة إلى قائمة", items)
    }

    private fun moveSongs(ids: List<Long>, folder: String) {
        store.moveTo(ids, folder)
        toast("نُقلت ${ids.size} إلى «$folder»")
        val d = detail
        if (d is Detail.Folder && d.name !in folderNames()) detail = null
        clearSelection(); render(false)
    }

    private fun newFolder() {
        ask("مجلد جديد", "إنشاء") { n ->
            store.addFolder(n); toast("تم إنشاء «$n»"); render(false)
        }
    }

    private fun newPlaylist() {
        ask("قائمة جديدة", "إنشاء") { n ->
            if (store.createPlaylist(n)) toast("تم إنشاء «$n»")
            else toast("الاسم موجود مسبقًا")
            render(false)
        }
    }

    private fun deleteFolder(name: String) {
        confirm("حذف المجلد «$name»؟ ستعود أغانيه إلى تصنيفها الأصلي", "حذف") {
            store.removeFolder(name)
            val d = detail
            if (d is Detail.Folder && d.name == name) detail = null
            render(false)
        }
    }

    private fun deletePlaylist(name: String) {
        confirm("حذف القائمة «$name»؟", "حذف") {
            store.deletePlaylist(name); render(false)
        }
    }

    private fun songMenu(s: Song, list: List<Song>, index: Int) {
        val items = mutableListOf<Pair<String, () -> Unit>>()
        items.add("▶  تشغيل" to { play(list, index) })
        items.add((if (store.isFav(s.id)) "♡  إزالة من المفضلة"
        else "♥  إضافة إلى المفضلة") to { store.toggleFav(s.id); render(false) })
        items.add("＋  إضافة إلى قائمة تشغيل" to {
            pickPlaylist { n ->
                store.addToPlaylist(n, listOf(s.id))
                toast("أُضيفت إلى «$n»"); render(false)
            }
        })
        items.add("📁  نقل إلى مجلد" to { pickFolder { f -> moveSongs(listOf(s.id), f) } })
        items.add("✏️  تعديل المعلومات والغلاف" to { editTags(s) })
        if (detail is Detail.Hidden)
            items.add("👁  إظهار في القوائم" to { hideSongs(listOf(s.id), false) })
        else
            items.add("🙈  إخفاء من القوائم" to { hideSongs(listOf(s.id), true) })
        when (val d = detail) {
            is Detail.Playlist -> {
                items.add("▲  تحريك للأعلى" to {
                    store.moveInPlaylist(d.name, s.id, -1); render(false)
                })
                items.add("▼  تحريك للأسفل" to {
                    store.moveInPlaylist(d.name, s.id, 1); render(false)
                })
                items.add("🗑  إزالة من القائمة" to {
                    store.removeFromPlaylist(d.name, listOf(s.id)); render(false)
                })
            }
            else -> {}
        }
        choose(s.title, items)
    }

    fun isSelecting(): Boolean = selecting

    private fun sortSongs(items: List<Song>): List<Song> = when (sort) {
        Sort.DEFAULT -> items
        Sort.TITLE -> items.sortedBy { it.title.lowercase() }
        Sort.ARTIST -> items.sortedBy { it.artist.lowercase() }
        Sort.ADDED -> items.sortedByDescending { it.added }
        Sort.PLAYS -> items.sortedByDescending { store.plays(it.id) }
        Sort.LENGTH -> items.sortedByDescending { it.duration }
    }

    private fun saveQueue() {
        val p = player ?: return
        val cur = p.currentMediaItemIndex
        val ids = ArrayList<Long>()
        var idx = 0
        for (i in 0 until p.mediaItemCount) {
            val s = byUri[p.getMediaItemAt(i).mediaId] ?: continue
            if (i == cur) idx = ids.size
            ids.add(s.id)
        }
        if (ids.isEmpty()) return
        store.saveQueue(ids, idx, p.currentPosition)
    }

    private fun restoreQueue() {
        if (restored) return
        val p = player ?: return
        if (allSongs.isEmpty()) return
        restored = true
        if (p.mediaItemCount > 0) return
        val all = allSongs.associateBy { it.id }
        val list = store.queueIds().mapNotNull { all[it] }
        if (list.isEmpty()) return
        val idx = store.queueIndex().coerceIn(0, list.size - 1)
        p.setMediaItems(list.map {
            MediaItem.Builder().setMediaId(it.uri)
                .setMediaMetadata(MediaMetadata.Builder()
                    .setTitle(it.title).setArtist(it.artist).build()).build()
        }, idx, store.queuePos())
        p.prepare()
        sync()
    }

    private fun showQueue() {
        val p = player ?: return
        val n = p.mediaItemCount
        if (n == 0) { toast("قائمة الانتظار فارغة"); return }
        val cur = p.currentMediaItemIndex
        val labels = (0 until n).map { i ->
            val m = p.getMediaItemAt(i)
            val t = byUri[m.mediaId]?.title ?: m.mediaMetadata.title?.toString() ?: "—"
            (if (i == cur) "▶  " else "${i + 1}.  ") + t
        }
        AlertDialog.Builder(this).setTitle(tr("قائمة الانتظار ($n)"))
            .setItems(labels.toTypedArray()) { _, i ->
                p.seekToDefaultPosition(i); p.play()
            }
            .setNegativeButton(tr("إغلاق"), null).show()
    }

    private fun playlistMenu(n: String) {
        val items = mutableListOf<Pair<String, () -> Unit>>()
        items.add("▶  تشغيل" to {
            val l = store.playlistIds(n).mapNotNull { byId[it] }
            if (l.isNotEmpty()) play(l, 0) else toast("القائمة فارغة")
        })
        items.add("✏️  إعادة تسمية" to {
            ask("إعادة تسمية القائمة", "حفظ", n) { nn ->
                if (!store.renamePlaylist(n, nn)) toast("الاسم مستخدم")
                render(false)
            }
        })
        items.add("📋  تكرار" to {
            store.duplicatePlaylist(n)
            render(false)
        })
        items.add("🗑  حذف" to {
            confirm("حذف القائمة «$n»؟", "حذف") {
                store.deletePlaylist(n)
                render(false)
            }
        })
        choose(n, items)
    }

    private fun sleepDialog() {
        val items = mutableListOf<Pair<String, () -> Unit>>()
        listOf(15, 30, 45, 60, 90).forEach { m -> items.add("$m دقيقة" to { setSleep(m) }) }
        items.add("إلغاء المؤقت" to { setSleep(0) })
        choose("مؤقت النوم", items)
    }

    private fun setSleep(minutes: Int) {
        val p = player ?: return
        store.sleepAt = if (minutes > 0)
            System.currentTimeMillis() + minutes * 60_000L else 0L
        p.sendCustomCommand(
            SessionCommand(MusicService.SLEEP, Bundle.EMPTY),
            Bundle().apply { putInt("min", minutes) }
        )
        toast(if (minutes > 0) "سيتوقف التشغيل بعد $minutes دقيقة" else "أُلغي المؤقت")
        render(false)
    }

    private fun load() {
        thread {
            val found = scan()
            runOnUiThread {
                if (found != rawSongs || rows.isEmpty()) {
                    rawSongs = found; rebuild(); render(false)
                }
                restoreQueue()
            }
        }
    }

    private fun scan(): List<Song> {
        val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val columns = mutableListOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED, MediaStore.Audio.Media.ALBUM
        )
        val hasGenre = Build.VERSION.SDK_INT >= 30
        if (hasGenre) columns.add(MediaStore.Audio.Media.GENRE)
        val out = mutableListOf<Song>()
        contentResolver.query(
            base, columns.toTypedArray(),
            "${MediaStore.Audio.Media.MIME_TYPE}=?", arrayOf("audio/mpeg"),
            MediaStore.Audio.Media.TITLE
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val uri = ContentUris.withAppendedId(base, id)
                var genre = (if (hasGenre) c.getString(6) else null)
                    ?: store.genreCache.getString("$id", null)
                if (genre == null) {
                    genre = readGenre(uri) ?: "غير معروف"
                    store.genreCache.edit().putString("$id", genre).apply()
                }
                out.add(Song(
                    id, c.getString(1) ?: "بدون عنوان",
                    c.getString(2) ?: "فنان غير معروف",
                    genre, uri.toString(), c.getLong(3),
                    (c.getString(5) ?: "").takeUnless {
                        it == "<unknown>" || it.isBlank()
                    } ?: "ألبوم غير معروف",
                    c.getLong(4)
                ))
            }
        }
        return out
    }

    private fun readGenre(uri: Uri): String? {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(this, uri)
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?.takeIf { it.isNotBlank() }
        } catch (e: Exception) { null } finally { r.release() }
    }

    private fun render(top: Boolean = true) {
        actions.removeAllViews()
        shownSongs = emptyList()
        val out = mutableListOf<Row>()
        val d = detail
        if (!granted()) {
            titleText = "SAYARI_MP3"; subText = ""
            out.add(Row.Custom { message("اسمح بالوصول إلى الملفات الصوتية من الإعدادات") })
        } else when {
            d != null -> detailRows(d, out)
            query.isNotEmpty() -> searchRows(out)
            else -> when (tab) {
                Tab.HOME -> homeRows(out)
                Tab.EXPLORE -> exploreRows(out)
                Tab.LIBRARY -> libraryRows(out)
                Tab.PLAYLISTS -> playlistRows(out)
                Tab.SETTINGS -> settingsRows(out)
            }
        }
        rows = out
        entered.clear()
        rowsAdapter.notifyDataSetChanged()
        if (top) lv.setSelection(0)
        chrome()
    }

    private fun chrome() {
        val d = detail
        back.text = if (selecting) "✕" else if (Tr.lang == "ar") "→" else "←"
        back.visibility = if (selecting || d != null || query.isNotEmpty())
            View.VISIBLE else View.GONE
        header.text = if (selecting) "${selected.size} محدد" else titleText
        sub.text = if (selecting)
            "من ${shownSongs.distinctBy { it.id }.size} أغنية معروضة"
        else subText
        val allOn = selecting && selected.containsAll(shownSongs.map { it.id })
        selAll.visibility = if (selecting) View.VISIBLE else View.GONE
        selAll.text = if (allOn) "إلغاء الكل" else "تحديد الكل"
        val searchable = d != null || tab == Tab.HOME ||
                tab == Tab.EXPLORE || tab == Tab.LIBRARY
        search.visibility = if (searchable) View.VISIBLE else View.GONE
        actions.visibility = if (selecting || actions.childCount == 0)
            View.GONE else View.VISIBLE
        selRemove.visibility = if (d is Detail.Playlist || d is Detail.Fav)
            View.VISIBLE else View.GONE
        selHideV.visibility = if (d is Detail.Hidden) View.GONE else View.VISIBLE
        selUnhideV.visibility = if (d is Detail.Hidden) View.VISIBLE else View.GONE
        if (selecting != barSelecting) {
            barSelecting = selecting
            val show = if (selecting) selBar else nav
            val hide = if (selecting) nav else selBar
            hide.visibility = View.GONE
            show.visibility = View.VISIBLE
            show.translationY = dp(70).toFloat()
            show.animate().translationY(0f).setDuration(280)
                .setInterpolator(DecelerateInterpolator()).start()
        }
    }

    private fun tracks(items: List<Song>, out: MutableList<Row>) {
        items.forEachIndexed { i, s -> out.add(Row.Track(s, items, i)) }
        shownSongs = shownSongs + items
    }

    private fun pill(name: String, c: Int, action: () -> Unit) {
        val v = centered(label(15f)).apply {
            text = name; background = box(c, 24)
            setPadding(0, dp(12), 0, dp(12))
            isClickable = true
            setOnClickListener { action() }
            pressable(0.94f)
        }
        actions.addView(v, lp(0, -2, 1f).apply {
            marginStart = dp(4); marginEnd = dp(4)
        })
    }

    private fun playPills(items: List<Song>) {
        if (items.isEmpty()) return
        pill("▶  تشغيل الكل", accent) { play(items, 0, false) }
        pill("🔀  عشوائي", card) { play(items, items.indices.random(), true) }
    }

    private fun folderCounts(): List<Pair<String, Int>> {
        val counts = songs.groupingBy { genreOf(it) }.eachCount()
        val names = (counts.keys + store.customFolders()).toSet()
        return names.map { it to (counts[it] ?: 0) }
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }
                .thenBy { it.first })
    }

    private fun homeRows(out: MutableList<Row>) {
        val folders = folderCounts()
        titleText = "SAYARI_MP3"
        subText = "${songs.size} أغنية • ${folders.size} مجلد"
        if (songs.isEmpty()) {
            out.add(Row.Custom { message("لا توجد ملفات MP3 على الجهاز بعد") })
            youtubeRows(out); return
        }
        playPills(songs)
        out.add(Row.Section("المجلدات"))
        out.add(Row.Custom {
            folderChips(folders, { name -> open(Detail.Folder(name)) }, { newFolder() })
        })
        youtubeRows(out)
        out.add(Row.Section("أُضيفت مؤخرًا"))
        tracks(songs.sortedByDescending { it.added }.take(5), out)
        val recent = store.recent().mapNotNull { byId[it] }.take(5)
        if (recent.isNotEmpty()) {
            out.add(Row.Section("استمعت مؤخرًا")); tracks(recent, out)
        }
        val top = songs.filter { store.plays(it.id) > 0 }
            .sortedByDescending { store.plays(it.id) }.take(5)
        if (top.isNotEmpty()) {
            out.add(Row.Section("الأكثر استماعًا")); tracks(top, out)
        }
        out.add(Row.Section("كل الأغاني")); tracks(songs, out)
    }

    private fun exploreRows(out: MutableList<Row>) {
        titleText = "استكشف"; subText = "تصفّح حسب المدة أو الفنان"
        out.add(Row.Section("حسب مدة الأغنية"))
        DurationClass.values().forEachIndexed { i, c ->
            val n = songs.count { c.contains(it.duration) }
            out.add(Row.Entry(c.icon, c.label, "${c.range} • $n أغنية",
                200 + i * 40, { open(Detail.Dur(c)) }))
        }
        val artists = songs.groupBy { it.artist }
            .entries.sortedByDescending { it.value.size }.take(60)
        if (artists.isNotEmpty()) {
            out.add(Row.Section("الفنانون"))
            artists.forEach { e ->
                out.add(Row.Entry("🎤", e.key, "${e.value.size} أغنية",
                    hueOf(e.key), { open(Detail.Artist(e.key)) }))
            }
        }
        val albums = songs.filter { it.album != "ألبوم غير معروف" }
            .groupBy { it.album }
            .entries.sortedByDescending { it.value.size }.take(60)
        if (albums.isNotEmpty()) {
            out.add(Row.Section("الألبومات"))
            albums.forEach { e ->
                out.add(Row.Entry("💿", e.key, "${e.value.size} أغنية",
                    hueOf(e.key), { open(Detail.Album(e.key)) }))
            }
        }
    }

    private fun libraryRows(out: MutableList<Row>) {
        val folders = folderCounts()
        val custom = store.customFolders()
        titleText = "المكتبة"
        subText = "${songs.size} أغنية • ${folders.size} مجلد"
        pill("＋  مجلد جديد", accent) { newFolder() }
        out.add(Row.Entry("🎵", "كل الأغاني",
            "${songs.size} أغنية • ${hm(songs.sumOf { it.duration })}",
            260, { open(Detail.All) }))
        out.add(Row.Entry("▶", "روابط YouTube",
            "${store.ytLinks().size} رابط محفوظ", 0, { open(Detail.Yt) }))
        out.add(Row.Section("المجلدات (${folders.size})"))
        folders.forEach { (name, n) ->
            val total = songs.filter { genreOf(it) == name }.sumOf { it.duration }
            val info = if (n == 0) "فارغ" else "$n أغنية • ${hm(total)}"
            val hold: (() -> Unit)? = if (name in custom) ({ deleteFolder(name) }) else null
            out.add(Row.Entry("📁", name, info, hueOf(name),
                { open(Detail.Folder(name)) }, hold))
        }
        if (folders.isEmpty())
            out.add(Row.Custom { message("لا توجد مجلدات بعد") })
    }

    private fun playlistRows(out: MutableList<Row>) {
        titleText = "قوائم التشغيل"; subText = "المفضلة وقوائمك الخاصة"
        pill("＋  قائمة جديدة", accent) { newPlaylist() }
        val favCount = songs.count { store.isFav(it.id) }
        out.add(Row.Entry("♥", "المفضلة", "$favCount أغنية", 330, { open(Detail.Fav) }))
        out.add(Row.Section("قوائم ذكية"))
        out.add(Row.Entry("🔥", "الأكثر استماعًا",
            "أعلى 50 حسب عدد مرات التشغيل", 20, { open(Detail.Smart(0)) }))
        out.add(Row.Entry("🆕", "أُضيفت حديثًا",
            "أحدث 50 أغنية على جهازك", 140, { open(Detail.Smart(1)) }))
        out.add(Row.Entry("💤", "منسيّة",
            "أغانٍ لم تسمعها منذ مدة", 230, { open(Detail.Smart(2)) }))
        val names = store.playlistNames()
        out.add(Row.Section("قوائمي (${names.size})"))
        names.forEach { n ->
            val c = store.playlistIds(n).count { it in byId }
            out.add(Row.Entry("🎶", n, "$c أغنية", hueOf(n),
                { open(Detail.Playlist(n)) }, { playlistMenu(n) }))
        }
        if (names.isEmpty()) out.add(Row.Custom {
            message("أنشئ قائمة، أو حدّد أغاني بنقر مطوّل ثم اختر «＋ قائمة»")
        })
    }

    private fun settingsRows(out: MutableList<Row>) {
        titleText = "الإعدادات"; subText = "SAYARI_MP3 • الإصدار 4.0"
        val left = store.sleepAt - System.currentTimeMillis()
        val sleepInfo = if (left > 0)
            "سيتوقف التشغيل بعد ${left / 60000 + 1} دقيقة" else "غير مفعّل"
        out.add(Row.Section("اللغة · Langue · Language"))
        out.add(Row.Entry("🌐", "اللغة · Langue · Language",
            langName(store.lang), 210, { langDialog() }))
        out.add(Row.Section("التشغيل"))
        out.add(Row.Entry("⏲", "مؤقت النوم", sleepInfo, 250, { sleepDialog() }))
        val eqName = if (store.eqPreset in Fx.presets.indices)
            Fx.presets[store.eqPreset].first else "متوقف"
        val bassName = when {
            store.bass <= 0 -> "متوقف"
            store.bass <= 300 -> "خفيف"
            store.bass <= 600 -> "متوسط"
            else -> "قوي"
        }
        out.add(Row.Section("الصوت"))
        out.add(Row.Entry("🎚", "المعادل الصوتي", eqName, 270, { eqDialog() }))
        out.add(Row.Entry("🔊", "تعزيز الباص", bassName, 10, { bassDialog() }))
        out.add(Row.Entry("⏩", "سرعة التشغيل",
            fmtSpeed(store.speed) + "x", 120, { speedDialog() }))
        out.add(toggleRow("🌗", "تلاشي بين الأغاني", 200, store.fade) { store.fade = !store.fade })
        out.add(toggleRow("📏", "تطبيع مستوى الصوت (ReplayGain)", 90, store.rgain) {
            store.rgain = !store.rgain
        })
        out.add(Row.Section("المظهر"))
        out.add(toggleRow("🎨", "ثيم ديناميكي من غلاف الأغنية", 300, store.dynTheme) {
            store.dynTheme = !store.dynTheme; refreshArt()
        })
        out.add(Row.Section("الخصوصية"))
        out.add(Row.Entry("🙈", "الأغاني المخفية",
            "${allSongs.count { store.isHidden(it.id) }} أغنية — لا تظهر إلا من هنا",
            340, { open(Detail.Hidden) }))
        out.add(Row.Section("YouTube"))
        out.add(Row.Entry("🎵", "جودة الصوت",
            YoutubeAudioExtractor.Quality.valueOf(store.ytQuality).label, 200,
            { ytQualityDialog() }))
        out.add(Row.Entry("🗑", "مسح ذاكرة التخزين المؤقت",
            "${YoutubeAudioExtractor.cacheSize()} رابط محفوظ", 30,
            { ytCacheDialog() }))
        out.add(Row.Section("النسخ الاحتياطي"))
        out.add(Row.Entry("💾", "حفظ نسخة احتياطية",
            "المفضلة والقوائم والمجلدات والإحصائيات", 160,
            { exportLauncher.launch("sayari-backup.json") }))
        out.add(Row.Entry("📥", "استعادة نسخة احتياطية",
            "يستبدل بياناتك الحالية", 40,
            { importLauncher.launch(arrayOf("*/*")) }))
        out.add(Row.Section("المكتبة"))
        out.add(Row.Entry("🔄", "إعادة مسح الأغاني",
            "${songs.size} أغنية حاليًا", 160, {
                if (granted()) { load(); toast("جارٍ المسح…") }
            }))
        out.add(Row.Entry("🧹", "مسح إحصائيات الاستماع",
            "الأكثر استماعًا وما استمعت مؤخرًا", 20, {
                confirm("مسح الإحصائيات؟", "مسح") {
                    store.clearStats(); toast("تم المسح"); render(false)
                }
            }))
        out.add(Row.Section("حول"))
        out.add(Row.Entry("👤", "المطور", "SAYARI Mohamed", 200, {
            try {
                startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/medsayari45-ctrl")))
            } catch (e: Exception) {}
        }))
        out.add(Row.Entry("📧", "البريد الإلكتروني", "medsayari45@hotmail.com", 120, {
            try {
                startActivity(Intent(Intent.ACTION_SENDTO,
                    Uri.parse("mailto:medsayari45@hotmail.com")))
            } catch (e: Exception) {}
        }))
        out.add(Row.Entry("ℹ️", "الإصدار", "4.0.0", 260, {}))
        out.add(Row.Entry("©", "حقوق النشر", "© 2026 SAYARI Mohamed", 300, {}))
    }

    private fun searchRows(out: MutableList<Row>) {
        val items = songs.filter {
            it.title.contains(query, true) ||
                    it.artist.contains(query, true) ||
                    it.album.contains(query, true)
        }
        titleText = "نتائج البحث"; subText = "${items.size} أغنية"
        playPills(items)
        if (items.isEmpty()) out.add(Row.Custom { message("لا توجد نتائج") })
        tracks(items, out)
    }

    private fun baseOf(d: Detail): List<Song> = when (d) {
        Detail.All -> songs
        Detail.Fav -> songs.filter { store.isFav(it.id) }
        is Detail.Folder -> songs.filter { genreOf(it) == d.name }
        is Detail.Dur -> songs.filter { d.cls.contains(it.duration) }
        is Detail.Artist -> songs.filter { it.artist == d.name }
        is Detail.Playlist -> store.playlistIds(d.name).mapNotNull { byId[it] }
        is Detail.Album -> songs.filter { it.album == d.name }
        Detail.Hidden -> allSongs.filter { store.isHidden(it.id) }
        is Detail.Smart -> smartList(d.kind)
        Detail.Yt -> emptyList()
    }

    private fun titleOf(d: Detail) = when (d) {
        Detail.All -> "كل الأغاني"
        Detail.Fav -> "المفضلة"
        is Detail.Folder -> d.name
        is Detail.Dur -> "أغانٍ ${d.cls.label}"
        is Detail.Artist -> d.name
        is Detail.Playlist -> d.name
        is Detail.Album -> d.name
        Detail.Hidden -> "الأغاني المخفية"
        is Detail.Smart -> arrayOf(
            "الأكثر استماعًا", "أُضيفت حديثًا", "منسيّة منذ مدة"
        )[d.kind.coerceIn(0, 2)]
        Detail.Yt -> "YouTube"
    }

    private fun emptyText(d: Detail) = when (d) {
        is Detail.Folder -> "المجلد فارغ — حدّد أغاني بنقر مطوّل ثم اختر «نقل»"
        Detail.Fav -> "لم تضف أي أغنية إلى المفضلة بعد"
        Detail.Hidden -> "لا توجد أغانٍ مخفية — أخفِ أغنية من قائمتها ⋮ أو بالتحديد المطوّل"
        is Detail.Playlist -> "القائمة فارغة — حدّد أغاني بنقر مطوّل ثم اختر «＋ قائمة»"
        else -> "لا توجد أغانٍ هنا"
    }

    private fun detailRows(d: Detail, out: MutableList<Row>) {
        if (d is Detail.Yt) { ytRows(out); return }
        val base = baseOf(d)
        var items = base
        val f = durFilter
        if (d !is Detail.Dur && f != null) items = items.filter { f.contains(it.duration) }
        if (query.isNotEmpty()) items = items.filter {
            it.title.contains(query, true) ||
                    it.artist.contains(query, true) ||
                    it.album.contains(query, true)
        }
        if (sort != Sort.DEFAULT) items = sortSongs(items)
        titleText = titleOf(d)
        val range = if (d is Detail.Dur) "${d.cls.range} • " else ""
        subText = "$range${items.size} أغنية • ${hm(items.sumOf { it.duration })}"
        playPills(items)
        if (d !is Detail.Dur && base.isNotEmpty()) {
            val classes = DurationClass.values()
            val labels = listOf("الكل") + classes.map { it.label }
            out.add(Row.Custom {
                chips(labels, if (f == null) 0 else f.ordinal + 1) { i ->
                    durFilter = if (i == 0) null else classes[i - 1]; render(false)
                }
            })
        }
        if (base.isNotEmpty()) {
            val sorts = Sort.values()
            val cur = sort
            out.add(Row.Custom {
                chips(sorts.map { "↕ ${it.label}" }, cur.ordinal) { i ->
                    sort = sorts[i]; render(false)
                }
            })
        }
        if (items.isEmpty()) {
            val msg = if (base.isEmpty()) emptyText(d) else "لا توجد نتائج"
            out.add(Row.Custom { message(msg) })
        }
        tracks(items, out)
    }

    private val rowsAdapter = object : BaseAdapter() {
        override fun getCount() = rows.size
        override fun getItem(position: Int): Any = rows[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val v = when (val r = rows[position]) {
                is Row.Section -> sectionView(r)
                is Row.Entry -> entryView(r)
                is Row.Track -> trackView(r)
                is Row.Custom -> r.build()
            }
            enter(v, position)
            return v
        }
    }

    private fun enter(v: View, pos: Int) {
        if (pos >= 14 || !entered.add(pos)) return
        v.alpha = 0f; v.translationY = dp(26).toFloat()
        v.animate().alpha(1f).translationY(0f).setStartDelay(pos * 40L)
            .setDuration(340).setInterpolator(DecelerateInterpolator(1.6f)).start()
    }

    private fun message(text: String) = centered(label(14f, muted)).apply {
        this.text = text; maxLines = 3
        setPadding(dp(16), dp(28), dp(16), dp(28))
    }

    private fun folderChips(
        folders: List<Pair<String, Int>>,
        onOpen: (String) -> Unit,
        onNew: () -> Unit
    ): View {
        val w = (resources.displayMetrics.widthPixels - dp(32)) / 2 - dp(8)
        val inner = row().apply { setPadding(dp(4), 0, 0, 0) }
        fun card(): LinearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = box(Color.BLACK, 12).apply {
                setStroke(dp(1), Color.parseColor("#2A2A3A"))
            }
            isClickable = true
            pressable(0.94f)
        }
        folders.forEach { (name, n) ->
            val c = card().apply {
                addView(label(15f, Color.WHITE).apply {
                    text = "📁 $name"; maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    maxWidth = w - dp(24)
                }, lp(0, -2, 1f))
                addView(label(13f, Color.parseColor("#B8B8C8")).apply {
                    text = " · $n"
                })
                setOnClickListener { onOpen(name) }
            }
            inner.addView(c, lp(w, -2).apply { marginEnd = dp(8) })
        }
        val add = card().apply {
            addView(label(15f, Color.WHITE).apply { text = "＋ مجلد جديد"; maxLines = 1 })
            setOnClickListener { onNew() }
        }
        inner.addView(add, lp(w, -2).apply { marginEnd = dp(8) })
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, dp(2), 0, dp(6))
            addView(inner)
        }
    }

    private fun chips(
        labels: List<String>, selectedIndex: Int, onClick: (Int) -> Unit
    ): View {
        val inner = row()
        labels.forEachIndexed { i, t ->
            val chip = label(13f).apply {
                text = t; setPadding(dp(14), dp(8), dp(14), dp(8))
                background = box(if (i == selectedIndex) accent else card, 20)
                isClickable = true
                setOnClickListener { onClick(i) }
                pressable(0.92f)
            }
            inner.addView(chip, lp(-2, -2).apply { marginEnd = dp(8) })
        }
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, dp(2), 0, dp(6))
            addView(inner)
        }
    }

    private fun sectionView(r: Row.Section) =
        bold(label(14f, muted)).apply {
            text = r.text
            setPadding(dp(4), dp(14), dp(4), dp(6))
        }

    private fun entryView(r: Row.Entry): View {
        val tile = centered(label(20f)).apply {
            text = r.icon; background = box(hsv(r.hue), 14)
        }
        val texts = column().apply {
            setPadding(dp(14), 0, dp(14), 0)
            addView(bold(label(16f)).apply { text = r.title })
            addView(label(13f, muted).apply { text = r.info })
        }
        val line = row().apply {
            background = box(card)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            addView(tile, lp(dp(48), dp(48)))
            addView(texts, lp(0, -2, 1f))
            addView(label(24f, muted).apply {
                text = if (Tr.lang == "ar") "‹" else "›"
            })
            isClickable = true
            setOnClickListener { r.click() }
            r.hold?.let { h ->
                setOnLongClickListener {
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    h(); true
                }
            }
            pressable()
        }
        return column().apply {
            setPadding(0, dp(4), 0, dp(4)); addView(line)
        }
    }

    private fun trackView(r: Row.Track): View {
        val s = r.song
        val playing = s.uri == player?.currentMediaItem?.mediaId
        val sel = s.id in selected
        val tile = FrameLayout(this).apply {
            background = box(if (sel) accent else hsv(hueOf(s.title)), 14)
        }
        when {
            sel -> tile.addView(
                centered(label(22f)).apply { text = "✓" },
                FrameLayout.LayoutParams(-1, -1)
            )
            playing -> tile.addView(
                EqView(this, Color.WHITE).apply { active = player?.isPlaying == true },
                FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER)
            )
            else -> tile.addView(
                centered(label(20f)).apply { text = "♪" },
                FrameLayout.LayoutParams(-1, -1)
            )
        }
        if (sel && s.id == lastToggled) { tile.pop(); lastToggled = -1L }
        val texts = column().apply {
            setPadding(dp(14), 0, dp(10), 0)
            addView(label(16f, if (playing) accent else Color.WHITE).apply { text = s.title })
            addView(label(13f, muted).apply { text = "${s.artist} • ${clock(s.duration)}" })
        }
        val line = row().apply {
            background = if (sel) outline(selFill, accent) else box(card)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            addView(tile, lp(dp(48), dp(48)))
            addView(texts, lp(0, -2, 1f))
            if (store.isFav(s.id)) addView(label(16f, pink).apply { text = "♥" })
            if (!selecting) addView(label(22f, muted).apply {
                text = "⋮"
                setPadding(dp(12), dp(8), dp(4), dp(8))
                contentDescription = Tr.t("خيارات")
                setOnClickListener { songMenu(s, r.list, r.index) }
            })
            isClickable = true
            setOnClickListener {
                when {
                    selecting -> toggle(s)
                    playing -> openNow()
                    else -> play(r.list, r.index)
                }
            }
            setOnLongClickListener {
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                if (selecting) toggle(s) else startSelect(s)
                true
            }
            pressable()
        }
        return column().apply {
            setPadding(0, dp(4), 0, dp(4)); addView(line)
        }
    }

    private fun openYt(isList: Boolean, id: String) {
        val videoUrl = if (isList)
            "https://www.youtube.com/playlist?list=$id"
        else
            "https://www.youtube.com/watch?v=$id"
        player?.pause()
        if (nowOpen) closeNow()
        store.addYt(YtLink(isList, id, ""))
        val qualityName = store.ytQuality
        val quality = try {
            YoutubeAudioExtractor.Quality.valueOf(qualityName)
        } catch (e: Exception) {
            YoutubeAudioExtractor.Quality.MEDIUM
        }
        YoutubeAudioExtractor.setQuality(quality)
        if (isList) {
            openYtPlaylist(videoUrl, id)
        } else {
            scope.launch {
                toast("جارٍ استخراج الصوت…")
                val info = YoutubeAudioExtractor.extract(videoUrl)
                if (info == null) { showYtError("تعذّر استخراج الصوت"); return@launch }
                store.addYt(YtLink(false, id, info.title))
                playYoutubeAudio(info)
                if (detail == null && query.isEmpty()) render(false)
            }
        }
    }

    private fun openYtPlaylist(playlistUrl: String, playlistId: String) {
        scope.launch {
            toast("جارٍ استخراج قائمة التشغيل…")
            val items = YoutubeAudioExtractor.extractPlaylist(playlistUrl)
            if (items.isEmpty()) { showYtError("تعذّر استخراج القائمة"); return@launch }
            store.addYt(YtLink(true, playlistId, "${items.size} فيديو", items.size))
            playYoutubePlaylist(items)
            if (detail == null && query.isEmpty()) render(false)
        }
    }

    private fun showYtError(title: String) {
        val msg = YoutubeAudioExtractor.lastError.ifEmpty { "unknown error" }
        AlertDialog.Builder(this).setTitle(tr(title)).setMessage(msg)
            .setPositiveButton("OK", null).show()
    }

    private fun playYoutubeAudio(info: YoutubeAudioExtractor.AudioInfo) {
        val p = player ?: return
        val item = MediaItem.Builder()
            .setMediaId(info.url)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(info.title)
                    .setArtist(info.artist)
                    .build()
            )
            .build()
        p.setMediaItem(item)
        p.prepare()
        p.play()
    }

    private fun playYoutubePlaylist(items: List<YoutubeAudioExtractor.AudioInfo>) {
        val p = player ?: return
        val mediaItems = items.map { info ->
            MediaItem.Builder()
                .setMediaId(info.url)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(info.title)
                        .setArtist(info.artist)
                        .build()
                )
                .build()
        }
        p.setMediaItems(mediaItems, 0, 0L)
        p.prepare()
        p.play()
        toast("جارٍ تشغيل ${items.size} فيديو")
    }

    private fun ytQualityDialog() {
        val qualities = YoutubeAudioExtractor.Quality.values()
        choose("جودة صوت YouTube", qualities.map { q ->
            ((if (store.ytQuality == q.name) "●  " else "○  ") + q.label) to {
                store.ytQuality = q.name
                YoutubeAudioExtractor.setQuality(q)
                toast("الجودة: ${q.label}")
                render(false)
            }
        })
    }

    private fun ytCacheDialog() {
        val size = YoutubeAudioExtractor.cacheSize()
        confirm("مسح ذاكرة التخزين المؤقت؟ ($size رابط محفوظ)", "مسح") {
            YoutubeAudioExtractor.clearCache()
            toast("تم المسح")
            render(false)
        }
    }

    private fun askYoutube() {
        val clip = try {
            (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager)
                .primaryClip?.getItemAt(0)?.text?.toString()
        } catch (e: Exception) { null }
        val pre = if (clip != null && YtParser.parse(clip) != null) clip else ""
        ask("رابط YouTube", "تشغيل", pre) { text ->
            val p = YtParser.parse(text)
            if (p == null) toast("رابط YouTube غير صالح")
            else openYt(p.first, p.second)
        }
    }

    private fun handleShared(i: Intent?) {
        val it2 = i ?: return
        if (it2.action != Intent.ACTION_SEND) return
        val text = it2.getStringExtra(Intent.EXTRA_TEXT) ?: return
        val p = YtParser.parse(text)
        if (p == null) toast("لا يوجد رابط YouTube صالح في المحتوى المشارك")
        else openYt(p.first, p.second)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShared(intent)
    }

    private fun ytEntry(l: YtLink): Row.Entry {
        val name = l.title.ifBlank {
            if (l.list) "قائمة YouTube" else "youtu.be/${l.id}"
        }
        val info = if (l.list) {
            if (l.count > 1) "قائمة تشغيل (${l.count} فيديو)" else "قائمة تشغيل YouTube"
        } else {
            "فيديو YouTube"
        }
        return Row.Entry("▶", name, info, hueOf(l.id),
            { openYt(l.list, l.id) }, {
                confirm("إزالة «$name» من السجل؟", "إزالة") {
                    store.removeYt(l.id); render(false)
                }
            })
    }

    private fun youtubeRows(out: MutableList<Row>) {
        val links = store.ytLinks()
        out.add(Row.Section("YouTube"))
        out.add(Row.Entry("🔗", "تشغيل رابط YouTube",
            "الصق رابط فيديو أو قائمة تشغيل", 0, { askYoutube() }))
        links.take(5).forEach { out.add(ytEntry(it)) }
        if (links.size > 5) out.add(Row.Entry("📋",
            "عرض كل الروابط (${links.size})", "السجل الكامل", 0,
            { open(Detail.Yt) }))
    }

    private fun ytRows(out: MutableList<Row>) {
        val links = store.ytLinks()
        titleText = "روابط YouTube"
        subText = "${links.size} رابط (حتى 20)"
        pill("＋  رابط جديد", accent) { askYoutube() }
        if (links.isEmpty())
            out.add(Row.Custom { message("لا توجد روابط محفوظة بعد") })
        links.forEach { out.add(ytEntry(it)) }
    }

    private fun play(items: List<Song>, index: Int, shuffle: Boolean? = null) {
        val p = player ?: return
        p.setMediaItems(items.map {
            MediaItem.Builder().setMediaId(it.uri)
                .setMediaMetadata(MediaMetadata.Builder()
                    .setTitle(it.title).setArtist(it.artist).build()).build()
        }, index, 0L)
        if (shuffle != null) p.shuffleModeEnabled = shuffle
        p.prepare(); p.play()
    }

    private val covers = android.util.LruCache<Long, Bitmap>(24)
    private val noCover = hashSetOf<Long>()
    private var artToken = 0
    private var themeNow = Color.parseColor("#8B5CF6")
    private var themeAnim: ValueAnimator? = null
    private var pendingCover = -1L
    private var swipeOk = true

    private fun applyTags(s: Song): Song =
        store.tagOf(s.id)?.let { s.copy(title = it.first, artist = it.second) } ?: s

    private fun rebuild() {
        allSongs = rawSongs.map { applyTags(it) }
        songs = allSongs.filter { !store.isHidden(it.id) }
        byId = songs.associateBy { it.id }
        byUri = allSongs.associateBy { it.uri }
    }

    private fun hideSongs(ids: List<Long>, hide: Boolean) {
        if (ids.isEmpty()) return
        store.setHidden(ids, hide); rebuild()
        toast(if (hide)
            "أُخفيت ${ids.size} — تجدها في الإعدادات ← الأغاني المخفية"
        else "أُظهرت ${ids.size}")
        clearSelection(); render(false)
    }

    private fun selHide(hide: Boolean) = hideSongs(picked().map { it.id }, hide)

    private fun editTags(s: Song) {
        val t = EditText(this).apply { setSingleLine(); setText(s.title); hint = tr("العنوان") }
        val a = EditText(this).apply { setSingleLine(); setText(s.artist); hint = tr("الفنان") }
        val cover = TV(this).apply {
            text = "🖼  تغيير الغلاف"; textSize = 16f
            setTextColor(accent); setPadding(0, dp(14), 0, dp(6))
            setOnClickListener { pendingCover = s.id; pickCover.launch(arrayOf("image/*")) }
        }
        val form = column().apply {
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(t); addView(a); addView(cover)
        }
        AlertDialog.Builder(this).setTitle(tr("تعديل المعلومات")).setView(form)
            .setPositiveButton(tr("حفظ")) { _, _ ->
                store.setTag(s.id,
                    t.text.toString().trim().ifEmpty { s.title },
                    a.text.toString().trim().ifEmpty { s.artist })
                rebuild(); render(false)
            }
            .setNeutralButton(tr("استعادة الأصل")) { _, _ ->
                store.clearTag(s.id); store.setCover(s.id, null)
                covers.remove(s.id); noCover.remove(s.id)
                rebuild(); lastId = null; render(false)
            }
            .setNegativeButton(tr("إلغاء"), null).show()
    }

    private val pickCover = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val id = pendingCover
        if (uri != null && id >= 0) thread {
            try {
                val bytes = contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                val bmp = decodeBitmap(bytes)
                if (bmp == null) { runOnUiThread { toast("تعذّر قراءة الصورة") }; return@thread }
                val dir = File(filesDir, "covers").apply { mkdirs() }
                val f = File(dir, "$id.jpg")
                f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                store.setCover(id, f.absolutePath)
                covers.remove(id); noCover.remove(id)
                runOnUiThread { toast("تم تغيير الغلاف"); lastId = null; sync() }
            } catch (e: Exception) { runOnUiThread { toast("تعذّر قراءة الصورة") } }
        }
    }

    private fun decodeBitmap(b: ByteArray): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(b, 0, b.size, o)
        var sample = 1
        while (o.outWidth / sample > 800) sample *= 2
        return BitmapFactory.decodeByteArray(b, 0, b.size,
            BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun loadCover(s: Song): Bitmap? {
        covers.get(s.id)?.let { return it }
        if (s.id in noCover) return null
        var bmp: Bitmap? = null
        val custom = store.coverOf(s.id)
        if (custom != null) bmp = try {
            decodeBitmap(File(custom).readBytes())
        } catch (e: Exception) { null }
        if (bmp == null) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(this, Uri.parse(s.uri))
                val pic = r.embeddedPicture
                if (pic != null) bmp = decodeBitmap(pic)
            } catch (e: Exception) { } finally { r.release() }
        }
        val found = bmp
        if (found != null) covers.put(s.id, found) else noCover.add(s.id)
        return found
    }

    private fun dominant(b: Bitmap): Int {
        val small = Bitmap.createScaledBitmap(b, 24, 24, true)
        val hsvBuf = FloatArray(3)
        var best = 0f
        var color = accent
        for (x in 0 until 24) for (y in 0 until 24) {
            Color.colorToHSV(small.getPixel(x, y), hsvBuf)
            val score = hsvBuf[1] * hsvBuf[2] * (if (hsvBuf[2] < 0.25f) 0.2f else 1f)
            if (score > best) {
                best = score
                color = Color.HSVToColor(floatArrayOf(
                    hsvBuf[0], hsvBuf[1].coerceIn(0.45f, 0.9f),
                    hsvBuf[2].coerceIn(0.55f, 0.9f)))
            }
        }
        return color
    }

    private fun refreshArt() {
        val s = currentSong()
        val token = ++artToken
        thread {
            val bmp = if (s != null) loadCover(s) else null
            val color = if (bmp != null) dominant(bmp)
            else hsv(hueOf(s?.title ?: ""), 0.6f, 0.7f)
            runOnUiThread { if (token == artToken) showArt(bmp, color) }
        }
    }

    private fun showArt(bmp: Bitmap?, color: Int) {
        if (bmp != null) {
            disc.background = RoundedBitmapDrawableFactory.create(resources, bmp)
                .apply { isCircular = true }
            discHole.visibility = View.GONE
            discNote.visibility = View.GONE
            miniArt.setImageBitmap(bmp)
            miniArt.visibility = View.VISIBLE
        } else {
            disc.background = discDrawable(hueOf(nowTitle.text.toString()))
            discHole.visibility = View.VISIBLE
            discNote.visibility = View.VISIBLE
            miniArt.visibility = View.GONE
        }
        applyTheme(if (store.dynTheme) color else accent)
    }

    private fun applyTheme(target: Int) {
        themeAnim?.cancel()
        val from = themeNow
        themeAnim = ValueAnimator.ofObject(ArgbEvaluator(), from, target).apply {
            duration = 600
            addUpdateListener {
                val c = it.animatedValue as Int
                themeNow = c
                nowView.background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(ColorUtils.blendARGB(bg, c, 0.45f), bg)
                )
                nowPlay.background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(c, ColorUtils.blendARGB(c, Color.BLACK, 0.4f))
                ).apply { shape = GradientDrawable.OVAL }
                nowSeek.progressTintList = ColorStateList.valueOf(c)
            }
            start()
        }
    }

    private val swipe by lazy {
        GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(
                e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float
            ): Boolean {
                if (e1 == null) return false
                val dx = e2.x - e1.x
                val dy = e2.y - e1.y
                if (abs(dy) > abs(dx) && dy > dp(120) && vy > 900f) {
                    closeNow(); return true
                }
                if (abs(dx) > abs(dy) && abs(dx) > dp(100) && abs(vx) > 900f) {
                    val p = player ?: return false
                    if (dx < 0) p.seekToNextMediaItem() else p.seekToPrevious()
                    disc.translationX = if (dx < 0) dp(70).toFloat() else -dp(70).toFloat()
                    disc.animate().translationX(0f).setDuration(320)
                        .setInterpolator(DecelerateInterpolator()).start()
                    return true
                }
                return false
            }
        })
    }

    private fun buildLyrics() {
        val close = label(34f).apply {
            text = "▾"
            setPaddingRelative(dp(8), dp(4), dp(20), dp(4))
            contentDescription = Tr.t("إغلاق")
            setOnClickListener { closeLyrics() }
        }
        lyricsTitle = centered(label(15f, muted)).apply { text = "الكلمات" }
        val imp = label(24f).apply {
            text = "📂"
            setPadding(dp(10), dp(4), dp(10), dp(4))
            contentDescription = Tr.t("استيراد كلمات")
            setOnClickListener { importLrc.launch(arrayOf("*/*")) }
        }
        val top = row().apply {
            addView(close); addView(lyricsTitle, lp(0, -2, 1f)); addView(imp)
        }
        lyricsBox = column().apply { setPadding(dp(8), dp(40), dp(8), dp(220)) }
        lyricsScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false; addView(lyricsBox)
        }
        lyricsView = column().apply {
            layoutDirection = dirFlag
            setBackgroundColor(bg)
            visibility = View.GONE
            isClickable = true
            setPadding(dp(24), dp(20), dp(24), dp(20))
            addView(top); addView(lyricsScroll, lp(-1, 0, 1f))
        }
    }

    private fun openLyrics() {
        if (currentSong() == null || lyricsOpen) return
        lyricsOpen = true
        lyricsView.translationY = resources.displayMetrics.heightPixels.toFloat()
        lyricsView.visibility = View.VISIBLE
        lyricsView.animate().translationY(0f).setDuration(380)
            .setInterpolator(DecelerateInterpolator(2f)).start()
        loadLyrics()
    }

    private fun closeLyrics() {
        if (!lyricsOpen) return
        lyricsOpen = false
        lyricsView.animate().translationY(resources.displayMetrics.heightPixels.toFloat())
            .setDuration(280).setInterpolator(AccelerateInterpolator())
            .withEndAction { if (!lyricsOpen) lyricsView.visibility = View.GONE }.start()
    }

    private fun loadLyrics() {
        val s = currentSong() ?: return
        lyricsTitle.text = s.title
        lyricLines = emptyList()
        showLyrics(emptyList(), "جارٍ التحميل…")
        thread {
            val l = Lyrics.load(this, s)
            runOnUiThread {
                if (currentSong()?.id == s.id) { lyricLines = l; showLyrics(l, null) }
            }
        }
    }

    private fun showLyrics(l: List<Lyrics.Line>, msg: String?) {
        lyricsBox.removeAllViews(); lyricIdx = -1
        if (l.isEmpty()) {
            lyricViews = emptyList()
            lyricsBox.addView(message(
                msg ?: "لا توجد كلمات لهذه الأغنية\nاضغط 📂 لاستيراد ملف .lrc"))
            return
        }
        val timed = l.any { it.t >= 0 }
        lyricViews = l.map { ln ->
            centered(bold(label(
                if (timed) 22f else 18f,
                if (timed) muted else Color.WHITE
            ))).apply {
                text = ln.text.ifEmpty { "♪" }
                maxLines = 8; ellipsize = null
                setPadding(dp(8), dp(10), dp(8), dp(10))
                alpha = if (timed) 0.55f else 1f
            }
        }
        lyricViews.forEach { lyricsBox.addView(it, lp(-1, -2)) }
    }

    private fun updateLyrics(pos: Long) {
        if (lyricViews.isEmpty() || lyricLines.none { it.t >= 0 }) return
        var idx = -1
        for (i in lyricLines.indices) {
            if (lyricLines[i].t <= pos) idx = i else break
        }
        if (idx == lyricIdx) return
        lyricIdx = idx
        lyricViews.forEachIndexed { i, v ->
            v.setTextColor(if (i == idx) Color.WHITE else muted)
            v.animate().alpha(if (i == idx) 1f else 0.55f).setDuration(250).start()
        }
        if (idx >= 0) {
            val v = lyricViews[idx]
            lyricsScroll.smoothScrollTo(0,
                (v.top - lyricsScroll.height / 2 + v.height / 2).coerceAtLeast(0))
        }
    }

    private val importLrc = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val s = currentSong()
        if (uri != null && s != null) thread {
            try {
                val text = contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                if (Lyrics.parse(text).isEmpty()) {
                    runOnUiThread { toast("الملف لا يحتوي كلمات") }; return@thread
                }
                Lyrics.saved(this, s.id).writeText(text)
                runOnUiThread { toast("تم استيراد الكلمات"); loadLyrics() }
            } catch (e: Exception) {
                runOnUiThread { toast("تعذّر قراءة الملف") }
            }
        }
    }

    private fun smartList(kind: Int): List<Song> = when (kind) {
        0 -> songs.filter { store.plays(it.id) > 0 }
            .sortedByDescending { store.plays(it.id) }.take(50)
        1 -> songs.sortedByDescending { it.added }.take(50)
        else -> {
            val recent = store.recent().toSet()
            songs.filter { it.id !in recent }
                .sortedWith(compareBy<Song>({ store.plays(it.id) }, { it.added })).take(50)
        }
    }

    private fun fmtSpeed(v: Float): String =
        if (v == v.toInt().toFloat()) v.toInt().toString() else v.toString()

    private fun toggleRow(
        icon: String, title: String, hue: Int, on: Boolean, flip: () -> Unit
    ) = Row.Entry(icon, title, if (on) "مفعّل ●" else "متوقف ○", hue,
        { flip(); render(false) })

    private fun fxChanged() {
        player?.sendCustomCommand(
            SessionCommand(MusicService.FX, Bundle.EMPTY), Bundle.EMPTY)
        render(false)
    }

    private fun eqDialog() {
        val items = mutableListOf<Pair<String, () -> Unit>>()
        items.add((if (store.eqPreset < 0) "●  " else "○  ") + "متوقف" to {
            store.eqPreset = -1; fxChanged()
        })
        Fx.presets.forEachIndexed { i, pr ->
            items.add((if (store.eqPreset == i) "●  " else "○  ") + pr.first to {
                store.eqPreset = i; fxChanged()
            })
        }
        choose("المعادل الصوتي", items)
    }

    private fun bassDialog() {
        val levels = listOf("متوقف" to 0, "خفيف" to 300, "متوسط" to 600, "قوي" to 1000)
        choose("تعزيز الباص", levels.map { (name, v) ->
            ((if (store.bass == v) "●  " else "○  ") + name) to {
                store.bass = v; fxChanged()
            }
        })
    }

    private fun speedDialog() {
        val speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
        choose("سرعة التشغيل", speeds.map { v ->
            ((if (store.speed == v) "●  " else "○  ") +
                    fmtSpeed(v) + "x") to {
                store.speed = v; player?.setPlaybackSpeed(v)
                sync(); render(false)
            }
        })
    }

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                contentResolver.openOutputStream(uri)?.use {
                    it.write(store.exportJson().toByteArray(Charsets.UTF_8))
                }
                toast("تم حفظ النسخة الاحتياطية")
            } catch (e: Exception) { toast("تعذّر حفظ الملف") }
        }
    }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) confirm(
            "استعادة النسخة؟ ستُستبدل المفضلة والقوائم والمجلدات والإحصائيات الحالية",
            "استعادة"
        ) {
            try {
                val text = contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                if (store.importJson(text)) {
                    toast("تمت الاستعادة"); recreate()
                } else toast("ملف النسخة غير صالح")
            } catch (e: Exception) { toast("تعذّر قراءة الملف") }
        }
    }

    private var noteRunning = false
    private var notePhase = 0
    private val noteStep = object : Runnable {
        override fun run() {
            if (!noteRunning) return
            if (notePhase == 0) {
                noteIn(); notePhase = 1; handler.postDelayed(this, 4400L)
            } else {
                noteOut(); notePhase = 0; handler.postDelayed(this, 3400L)
            }
        }
    }

    private fun noteSpacing(from: Float, to: Float, ms: Long) {
        ValueAnimator.ofFloat(from, to).apply {
            duration = ms
            addUpdateListener { discNote.letterSpacing = it.animatedValue as Float }
            start()
        }
    }

    private fun noteIn() {
        discNote.translationY = dp(8).toFloat()
        discNote.scaleX = 0.9f; discNote.scaleY = 0.9f
        discNote.animate().alpha(0.85f).scaleX(1f).scaleY(1f)
            .translationY(0f).setDuration(900)
            .setInterpolator(DecelerateInterpolator(1.6f)).start()
        noteSpacing(0.4f, 0.1f, 1100)
    }

    private fun noteOut() {
        discNote.animate().alpha(0f).scaleX(1.06f).scaleY(1.06f)
            .translationY(-dp(6).toFloat()).setDuration(900)
            .setInterpolator(AccelerateInterpolator()).start()
        noteSpacing(0.1f, 0.35f, 900)
    }

    private fun startNote() {
        if (noteRunning) return
        noteRunning = true; notePhase = 0; handler.post(noteStep)
    }

    private fun stopNote() {
        noteRunning = false
        handler.removeCallbacks(noteStep)
        discNote.animate().alpha(0.28f).scaleX(1f).scaleY(1f)
            .translationY(0f).setDuration(500).start()
    }

    private fun tabName(t: Tab): String =
        if (Tr.lang == "fr")
            arrayOf("Accueil", "Explorer", "Bibliothèque",
                "Playlists", "Réglages")[t.ordinal]
        else t.label

    private fun langName(code: String) = when (code) {
        "fr" -> "Français"; "en" -> "English"; else -> "العربية"
    }

    private fun langDialog() {
        val langs = listOf("ar", "fr", "en")
        choose("اللغة · Langue · Language", langs.map { code ->
            ((if (store.lang == code) "●  " else "○  ") +
                    langName(code)) to { setLang(code) }
        })
    }

    private fun setLang(code: String) {
        if (code == store.lang) return
        store.lang = code; Tr.lang = code
        recreate()
    }
}
