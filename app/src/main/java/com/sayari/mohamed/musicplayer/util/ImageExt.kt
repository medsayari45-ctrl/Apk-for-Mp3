package com.sayari.mohamed.musicplayer.util

import android.widget.ImageView
import coil.load
import com.sayari.mohamed.musicplayer.R

fun ImageView.loadCover(uri: String, customPath: String? = null) {
    val source: Any = when {
        customPath != null && java.io.File(customPath).exists() -> java.io.File(customPath)
        else -> uri
    }
    load(source) {
        crossfade(300)
        placeholder(R.drawable.play)
        error(R.drawable.play)
        size(512, 512)
    }
}
