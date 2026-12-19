package com.sayari.mohamed.musicplayer.util

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * @author SAYARI Mohamed
 */
fun View.hideSystemBars() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        insets
    }
}

fun View.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
fun View.sp(v: Float): Float = v * resources.displayMetrics.scaledDensity
