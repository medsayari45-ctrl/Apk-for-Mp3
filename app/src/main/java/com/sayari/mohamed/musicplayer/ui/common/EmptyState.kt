package com.sayari.mohamed.musicplayer.ui.common

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.sayari.mohamed.musicplayer.util.Tr

class EmptyStateView(
    ctx: Context, icon: String, title: String, subtitle: String? = null,
    actionText: String? = null, onAction: (() -> Unit)? = null
) : LinearLayout(ctx) {
    init {
        orientation = VERTICAL; gravity = Gravity.CENTER
        setPadding(dp(32), dp(48), dp(32), dp(48))
        addView(TextView(ctx).apply {
            text = icon; textSize = 64f; gravity = Gravity.CENTER; alpha = 0.5f
        })
        addView(TextView(ctx).apply {
            text = Tr.t(title); textSize = 20f; setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(8))
        })
        if (!subtitle.isNullOrEmpty()) {
            addView(TextView(ctx).apply {
                text = Tr.t(subtitle); textSize = 14f
                setTextColor(Color.parseColor("#9A9AB0")); gravity = Gravity.CENTER
                maxLines = 3; setPadding(dp(16), 0, dp(16), dp(20))
            })
        }
        if (actionText != null && onAction != null) {
            addView(TextView(ctx).apply {
                text = Tr.t(actionText); textSize = 15f; setTextColor(Color.WHITE)
                setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
                setPadding(dp(24), dp(12), dp(24), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#8B5CF6")); cornerRadius = dp(24).toFloat()
                }
                isClickable = true; setOnClickListener { onAction() }
                pressable(0.94f)
            })
        }
    }
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
