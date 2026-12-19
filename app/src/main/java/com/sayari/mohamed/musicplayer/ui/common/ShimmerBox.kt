package com.sayari.mohamed.musicplayer.ui.common

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator

class ShimmerBox(ctx: Context) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var offset = 0f
    private val anim = ValueAnimator.ofFloat(-1f, 1f).apply {
        duration = 1200; repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { offset = it.animatedValue as Float; invalidate() }
    }
    override fun onAttachedToWindow() {
        super.onAttachedToWindow(); if (!anim.isStarted) anim.start()
    }
    override fun onDetachedFromWindow() {
        anim.cancel(); super.onDetachedFromWindow()
    }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat()
        if (w == 0f || h == 0f) return
        paint.shader = LinearGradient(
            offset * w, 0f, (offset + 0.5f) * w, 0f,
            intArrayOf(
                Color.parseColor("#1C1C29"), Color.parseColor("#2A2A3A"),
                Color.parseColor("#1C1C29")
            ), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(0f, 0f, w, h, 16f, 16f, paint)
    }
}
