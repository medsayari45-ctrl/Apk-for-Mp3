package com.sayari.mohamed.musicplayer.ui.common

import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator

fun View.pressable(scale: Float = 0.96f) {
    setOnTouchListener { v, e ->
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN ->
                v.animate().scaleX(scale).scaleY(scale)
                    .setDuration(90).setInterpolator(null).start()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                v.animate().scaleX(1f).scaleY(1f)
                    .setDuration(260)
                    .setInterpolator(OvershootInterpolator(2.5f)).start()
        }
        false
    }
}

fun View.pop() {
    scaleX = 0.7f; scaleY = 0.7f
    animate().scaleX(1f).scaleY(1f).setDuration(380)
        .setInterpolator(OvershootInterpolator(3f)).start()
}
