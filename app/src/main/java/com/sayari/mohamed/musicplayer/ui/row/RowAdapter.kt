package com.sayari.mohamed.musicplayer.ui.row

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.sayari.mohamed.musicplayer.MainActivity
import com.sayari.mohamed.musicplayer.ui.common.EqView
import com.sayari.mohamed.musicplayer.ui.common.pressable
import com.sayari.mohamed.musicplayer.util.Tr

class RowAdapter(
    private val host: MainActivity,
    private val callbacks: Callbacks
) : ListAdapter<Row, RecyclerView.ViewHolder>(RowDiffCallback()) {

    interface Callbacks {
        fun onTrackClick(row: Row.Track)
        fun onTrackLongClick(row: Row.Track)
        fun onTrackMenuClick(row: Row.Track)
        fun onEntryClick(row: Row.Entry)
        fun onEntryLongClick(row: Row.Entry)
    }

    companion object {
        private const val TYPE_SECTION = 0
        private const val TYPE_ENTRY = 1
        private const val TYPE_TRACK = 2
        private const val TYPE_CUSTOM = 3
    }

    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is Row.Section -> TYPE_SECTION
        is Row.Entry -> TYPE_ENTRY
        is Row.Track -> TYPE_TRACK
        is Row.Custom -> TYPE_CUSTOM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val v: View = when (viewType) {
            TYPE_SECTION -> createSectionView()
            TYPE_ENTRY -> createEntryView()
            TYPE_TRACK -> createTrackView()
            TYPE_CUSTOM -> FrameLayout(host)
            else -> throw IllegalArgumentException("Unknown viewType")
        }
        return object : RecyclerView.ViewHolder(v) {}
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = getItem(position)) {
            is Row.Section -> bindSection(holder.itemView as TextView, row)
            is Row.Entry -> bindEntry(holder.itemView as LinearLayout, row)
            is Row.Track -> bindTrack(holder.itemView as LinearLayout, row)
            is Row.Custom -> bindCustom(holder.itemView as FrameLayout, row)
        }
    }

    private fun createSectionView(): TextView = TextView(host).apply {
        textSize = 14f
        setTextColor(Color.parseColor("#9A9AB0"))
        setTypeface(typeface, Typeface.BOLD)
        setPadding(dp(4), dp(14), dp(4), dp(6))
        maxLines = 1; ellipsize = TextUtils.TruncateAt.END
    }

    private fun bindSection(v: TextView, r: Row.Section) { v.text = Tr.t(r.text) }

    private fun createEntryView(): LinearLayout = LinearLayout(host).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun bindEntry(v: LinearLayout, r: Row.Entry) {
        v.removeAllViews()
        val line = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1C1C29")); cornerRadius = dp(16).toFloat()
            }
            setPadding(dp(12), dp(10), dp(12), dp(10))
            isClickable = true
            setOnClickListener { callbacks.onEntryClick(r) }
            if (r.hold != null) {
                setOnLongClickListener {
                    performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                    r.hold?.invoke(); true
                }
            }
            pressable()
        }
        val tile = TextView(host).apply {
            text = r.icon; textSize = 20f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(hsv(r.hue)); cornerRadius = dp(14).toFloat()
            }
        }
        line.addView(tile, LinearLayout.LayoutParams(dp(48), dp(48)))
        val texts = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, dp(14), 0)
        }
        texts.addView(TextView(host).apply {
            text = Tr.t(r.title); textSize = 16f; setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD); maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        texts.addView(TextView(host).apply {
            text = Tr.t(r.info); textSize = 13f
            setTextColor(Color.parseColor("#9A9AB0")); maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        line.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
        line.addView(TextView(host).apply {
            text = if (Tr.lang == "ar") "‹" else "›"
            textSize = 24f; setTextColor(Color.parseColor("#9A9AB0"))
        })
        v.addView(line, LinearLayout.LayoutParams(-1, -2))
    }

    private fun createTrackView(): LinearLayout = LinearLayout(host).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun bindTrack(v: LinearLayout, r: Row.Track) {
        v.removeAllViews()
        val s = r.song
        val selFill = Color.parseColor("#2A2145")
        val accent = Color.parseColor("#8B5CF6")
        val pink = Color.parseColor("#EC4899")
        val line = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = if (r.isSelected)
                GradientDrawable().apply {
                    setColor(selFill); cornerRadius = dp(16).toFloat()
                    setStroke(dp(2), accent)
                }
            else
                GradientDrawable().apply {
                    setColor(Color.parseColor("#1C1C29")); cornerRadius = dp(16).toFloat()
                }
            setPadding(dp(12), dp(10), dp(12), dp(10))
            isClickable = true
            setOnClickListener { callbacks.onTrackClick(r) }
            setOnLongClickListener {
                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                callbacks.onTrackLongClick(r); true
            }
            pressable()
        }
        val tile = FrameLayout(host).apply {
            background = GradientDrawable().apply {
                setColor(if (r.isSelected) accent else hsv(hueOf(s.title)))
                cornerRadius = dp(14).toFloat()
            }
        }
        when {
            r.isSelected -> tile.addView(TextView(host).apply {
                text = "✓"; textSize = 22f; gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                layoutParams = FrameLayout.LayoutParams(-1, -1)
            })
            r.isPlaying -> tile.addView(
                EqView(host, Color.WHITE).apply { active = true },
                FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER)
            )
            else -> tile.addView(TextView(host).apply {
                text = "♪"; textSize = 20f; gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                layoutParams = FrameLayout.LayoutParams(-1, -1)
            })
        }
        line.addView(tile, LinearLayout.LayoutParams(dp(48), dp(48)))
        val texts = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, dp(10), 0)
        }
        texts.addView(TextView(host).apply {
            text = s.title; textSize = 16f
            setTextColor(if (r.isPlaying) accent else Color.WHITE)
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
        })
        texts.addView(TextView(host).apply {
            text = "${s.artist} • ${clock(s.duration)}"
            textSize = 13f; setTextColor(Color.parseColor("#9A9AB0"))
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
        })
        line.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
        if (r.isFav) {
            line.addView(TextView(host).apply {
                text = "♥"; textSize = 16f; setTextColor(pink)
            })
        }
        if (!host.isSelecting()) {
            line.addView(TextView(host).apply {
                text = "⋮"; textSize = 22f
                setTextColor(Color.parseColor("#9A9AB0"))
                setPadding(dp(12), dp(8), dp(4), dp(8))
                contentDescription = Tr.t("خيارات")
                setOnClickListener { callbacks.onTrackMenuClick(r) }
            })
        }
        v.addView(line, LinearLayout.LayoutParams(-1, -2))
    }

    private fun bindCustom(v: FrameLayout, r: Row.Custom) {
        v.removeAllViews()
        v.addView(r.build(), FrameLayout.LayoutParams(-1, -2))
    }

    private fun dp(v: Int): Int = (v * host.resources.displayMetrics.density).toInt()
    private fun hueOf(seed: String): Int = (seed.hashCode() and 0x7fffffff) % 360
    private fun hsv(h: Int, s: Float = 0.55f, v: Float = 0.6f): Int =
        Color.HSVToColor(floatArrayOf(((h % 360) + 360) % 360f, s, v))
    private fun clock(ms: Long): String =
        String.format(java.util.Locale.US, "%d:%02d", ms / 60000, ms / 1000 % 60)
}
